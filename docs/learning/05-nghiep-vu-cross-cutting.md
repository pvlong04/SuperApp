# 05 — Nghiệp vụ Cross-cutting (chất keo của SuperApp)

> Đọc xong file này, bạn hiểu: **Auth / Identity, Loyalty point, Voucher engine, Notification, Referral, Support hoạt động ra sao và vì sao chúng phải dùng chung cho cả 3 trụ**.

| Bạn sẽ hiểu | Map đến |
|---|---|
| Identity & SSO 3 app | `02-use-cases/cross-domain.md` §1 |
| Loyalty point + tier | UC-X-03 |
| Voucher engine | UC-X-04 |
| Referral | UC-X-05 |
| Notification | UC-X-07 |
| Customer Support | UC-X-10 |
| Universal Activity Event | `02-use-cases/cross-domain.md` §8 |

---

## 1. Tại sao "cross-cutting" lại là quan trọng nhất?

Một SuperApp **không phải** là 3 app stacked. Nó là **3 app chia chung kernel**:

```
                ┌────────────────────────────┐
                │  Shared Kernel             │
                │  IAM • Wallet • Loyalty •  │
                │  Voucher • Notification •  │
                │  CDP                       │
                └──────────┬─────────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        ▼                  ▼                  ▼
   Marketplace         Delivery           FinTech
```

**Nếu shared kernel yếu, SuperApp trở thành "app + app + app"** và **không có lợi thế cạnh tranh** so với việc dùng 3 app riêng.

> **Mọi quyết định ưu tiên phải hỏi:** *"Cái này có làm shared kernel mạnh lên không?"*

---

## 2. Identity & Auth

### 2.1 Khái niệm

Mỗi user có **1 tài khoản** duy nhất → dùng cho cả 3 trụ → tích point chung → ví chung.

Có 3 client app: Customer / Driver / Merchant. **Cùng 1 user** có thể vừa là customer (mua hàng) vừa là seller (bán hàng) — không cần 2 tài khoản.

→ Cần **1 Identity Provider (IDP) duy nhất**, 3 client.

### 2.2 OAuth2 / OIDC / JWT — phân biệt

| Thuật ngữ | Là gì |
|---|---|
| **OAuth2** | Protocol ủy quyền (authorization) — "client A có quyền truy cập tài nguyên của user X" |
| **OIDC** (OpenID Connect) | Mở rộng OAuth2 cho authentication — biết user là **AI** |
| **JWT** | Định dạng token JSON có chữ ký, mang thông tin user — không phải protocol |
| **Access Token** | Token dùng để gọi API (TTL ngắn 15p) |
| **Refresh Token** | Token đổi access mới (TTL dài 30 ngày, có thể revoke) |
| **ID Token** | Token chứa thông tin user (chỉ OIDC) |

### 2.3 Mobile login flow (PKCE)

Mobile **không lưu được client_secret** an toàn → dùng **PKCE** (Proof Key for Code Exchange).

```mermaid
sequenceDiagram
    actor U as User
    participant APP as Mobile App
    participant IDP as Identity Provider
    participant API as API Backend

    APP->>APP: code_verifier = random()
    APP->>APP: code_challenge = SHA256(code_verifier)
    APP->>IDP: /authorize?challenge=...
    IDP->>U: Hỏi login + consent
    U->>IDP: Cung cấp credential + OTP
    IDP-->>APP: redirect superapp://callback?code=...
    APP->>IDP: /token (code + code_verifier)
    IDP-->>APP: access_token + refresh_token + id_token
    APP->>API: Authorization: Bearer access_token
    API-->>APP: data
```

### 2.4 Refresh token rotation

Mỗi lần gọi `/auth/refresh`:
- Cấp access mới.
- **Cấp refresh mới** + revoke refresh cũ.
- Lưu `parent_token_id` → nếu phát hiện refresh cũ được dùng lại sau khi rotated → **suspect token stolen** → revoke toàn bộ session.

### 2.5 MFA — Multi-Factor Authentication

| Yếu tố | Loại | Ví dụ |
|---|---|---|
| Knowledge (biết) | Password, PIN | "Abc@1234" |
| Possession (có) | OTP SMS, TOTP, hardware key | Google Authenticator |
| Inherence (là) | Biometric | FaceID, vân tay |

**Dự án này:** bắt buộc 2 yếu tố cho transaction lớn (P2P > 20tr, withdraw > 5tr) — password/PIN + (OTP hoặc biometric).

### 2.6 Single Sign-On giữa 3 app

Cùng 1 IDP, 3 client (Customer / Driver / Merchant). User login Customer app → token chia sẻ cookie / shared keychain → Driver app cũng login luôn (nếu cùng tài khoản).

> ⚠️ Tuy nhiên, vai trò khác nhau (driver có quyền `delivery.drive`, customer không). Token chứa `scope` để phân biệt; backend check scope mỗi endpoint.

---

## 3. Loyalty Engine — Point thống nhất

### 3.1 Khái niệm

User tiêu ở **bất kỳ trụ nào** → tích **point chung**. Đổi điểm tại bất kỳ trụ nào.

**Rule tích (cấu hình động, không hard-code):**

| Hành động | Point |
|---|---|
| Marketplace: 1.000đ chi | 1 |
| Delivery food: 1.000đ chi | 1 |
| Delivery ride: 1.000đ chi | 2 (boost) |
| Wallet QR pay: 1.000đ chi | 1 |
| Topup lần đầu | 100 |
| Referral thành công | 500 |

**Rule đổi:**
- 1 point = 1đ giảm thẳng khi checkout (mọi domain).
- 1.000 point = voucher 15.000đ Marketplace.
- Đổi quà thực tế tại "Reward Center".

### 3.2 Point = Mini-ledger (append-only)

Giống như tiền, point **không được UPDATE/DELETE**. Mỗi earn/redeem/expire là 1 row trong `loyalty_transactions`.

→ Balance = derived view; có thể rebuild bất cứ lúc nào.

### 3.3 Flow tích

```mermaid
sequenceDiagram
    participant ORD as order-mp-service
    participant K as Kafka
    participant LOY as loyalty-service
    participant NOT as notification-service

    ORD->>K: publish super.activity.v1<br/>{event_type:ORDER_COMPLETED, user, amount:200000}
    K->>LOY: consume
    LOY->>LOY: rule check: 1k=1pt → +200 pt
    LOY->>LOY: INSERT loyalty_transactions (EARN, 200)
    LOY->>K: publish loyalty.earned.v1
    K->>NOT: consume
    NOT->>NOT: push "Bạn vừa tích 200 pt"
```

### 3.4 Tier Membership

4 cấp: Bronze → Silver → Gold → Platinum.

Xét theo **tổng chi tiêu rolling 6 tháng** + tần suất.

**Vấn đề junior thường gặp:** tính rolling 6 tháng mỗi request? = O(n) full scan. Sai.

**Cách đúng:** snapshot tier vào `loyalty_accounts.tier`. Cron daily recompute với window slide (giữ aggregate 6 tháng đã tính, trừ ngày cũ nhất, cộng ngày mới).

**Quyền lợi:**

| Tier | Quyền lợi |
|---|---|
| Bronze | Mặc định |
| Silver | +1.5x point MP, free-ship 1 đơn/tháng |
| Gold | +2x point all, priority CS, free-ship 5 đơn/tháng, miễn phí rút Wallet 5 lần/tháng |
| Platinum | +3x point, dedicated CS, ưu tiên matching driver, ưu đãi merchant partner |

### 3.5 Hết hạn point

Point hết hạn sau **12 tháng không phát sinh** giao dịch. Warning trước 30 ngày. Khi expire: 1 row `EXPIRE` trong ledger.

> Quy tắc: hủy đơn / refund → reverse point đã earn.

---

## 4. Voucher Engine

### 4.1 Vì sao 1 engine duy nhất cho 3 domain?

Nếu mỗi domain có voucher riêng:
- User không hiểu cái nào dùng cho cái nào.
- Voucher chéo ("đặt food 100k tặng voucher 30k Marketplace") không làm được.
- Loyalty không track tổng được.

→ **1 voucher service, 1 schema, 1 API validate**, cấu hình `target_domain` (MP / DL_FOOD / DL_RIDE / FT / ALL).

### 4.2 Voucher attribute (tóm tắt)

| Field | Mục đích |
|---|---|
| `code` | Optional, nếu là public code user gõ |
| `target_domain` | MP / DL_FOOD / DL_RIDE / FT / ALL |
| `benefit_type` | FLAT / PERCENT / FREE_SHIP / CASHBACK |
| `benefit_value` | Số tiền hoặc % |
| `max_discount` | Cap cho PERCENT |
| `condition` (JSONB) | DSL: `min_order`, `first_time`, `seller_id`,... |
| `quota_global` | Tổng số lần dùng |
| `quota_per_user` | Per user |
| `quota_per_day` | Per ngày |
| `funding_source` | PLATFORM / SELLER / PARTNER — **AI TRẢ TIỀN** |
| `valid_from`, `valid_to` | Thời gian hiệu lực |

### 4.3 Funding source — vì sao quan trọng?

Khi voucher giảm 30k cho user, **ai chịu khoản 30k đó?**

| Source | Ý nghĩa | Ledger impact |
|---|---|---|
| `PLATFORM` | SuperApp trả (marketing budget) | `DR platform_marketing_expense, CR ...` |
| `SELLER` | Seller trả (khuyến mãi của họ) | Trừ vào payout của seller |
| `PARTNER` | Đối tác sponsor (Coca, Samsung) | Bill partner riêng |

Sai funding = nhầm hạch toán = sai báo cáo thuế.

### 4.4 Race condition trên quota

Voucher chỉ còn 1 lượt → 100 user click cùng lúc. **Sai cách:**
```
quota_remaining = SELECT used FROM vouchers WHERE id=?  -- 100 user thấy =999
INSERT voucher_redemptions ...
UPDATE vouchers SET used = used + 1                     -- 100 cái cùng update, có thể bị > quota
```

**Đúng cách (atomic):**

Dùng Redis INCR — đếm số lượt dùng:
```
INCR voucher:V123:used
GET → nếu > quota_global → REJECT + DECR back
ELSE → cho phép
```

Hoặc dùng SQL atomic:
```sql
UPDATE vouchers
SET used_global = used_global + 1
WHERE id = ? AND used_global < quota_global
RETURNING used_global;
```
Nếu RETURNING 0 rows → quota exceeded.

### 4.5 Validate + Apply tách bạch

| Endpoint | Mục đích |
|---|---|
| `POST /vouchers/validate` | Kiểm tra (không khóa quota) — dùng để hiển thị "voucher hợp lệ, giảm 30k" |
| `POST /vouchers/apply` | Khóa quota atomic — chỉ gọi tại bước cuối của saga place-order |
| `POST /vouchers/revert` | Trả quota lại nếu order bị cancel |

---

## 5. Referral Program

**Quy tắc mẫu:**
- Người giới thiệu (Referrer) nhận 50.000đ vào Wallet khi Referee:
  - Hoàn tất KYC L1, **VÀ**
  - Có 1 giao dịch thực ≥ 50.000đ trong 30 ngày.
- Referee nhận voucher 50.000đ ngay khi đăng ký bằng code.

### 5.1 Anti-abuse

Đây là **đầu tiên** mà fraudster tấn công — tạo nhiều tài khoản giả để cày referral.

**Checks:**
- Cùng `device_fingerprint` không cho referral.
- Cùng IP, cùng wifi → flag.
- CCCD đã dùng → reject.
- Referee KYC trùng địa chỉ với referrer → manual review.
- Limit 50 referral / referrer / tháng.

### 5.2 Schema

```
referral_codes(user_id PK, code UNIQUE) -- mỗi user 1 code
referrals(
  referrer_user_id,
  referee_user_id,
  status PENDING/QUALIFIED/REWARDED/REJECTED,
  device_fp_hash,
  ip_hash,
  ...
)
```

---

## 6. Notification — multi-channel

5 channel: **Push, SMS, Email, In-app, Zalo OA**.

### 6.1 Adapter pattern

Mỗi channel có adapter riêng (FCM adapter, Twilio adapter, SES adapter,...). `notification-service` chọn adapter dựa trên:
- User preference (channel nào on).
- Loại notification (P0 đi SMS, normal đi push).
- Locale (template tiếng Việt / Anh).

```mermaid
flowchart LR
    A[business event] --> B[notification-service]
    B --> C{Choose channel}
    C --> D1[FCM Adapter]
    C --> D2[APNs Adapter]
    C --> D3[Twilio SMS Adapter]
    C --> D4[SendGrid Email Adapter]
    C --> D5[Zalo ZNS Adapter]
```

### 6.2 Template system

Không hard-code text trong code. Mỗi template có:
- `code` (vd `ORDER_PLACED`)
- `channel`
- `locale`
- `title_template`, `body_template` (handlebar style: `{{orderId}}, total: {{total}}`)
- `variables` (list)

Khi gửi: `notification.Send(user_id, template_code, variables)`.

### 6.3 Throttle + Dedup

- Không spam: 1 user max 5 push/giờ (trừ P0).
- Dedup: cùng template + cùng key (`orderId`) trong 5 phút → skip.

### 6.4 Quiet hours

User config `quiet_hours_start = 22:00, end = 07:00`. Push delay tới sáng (trừ P0 như "wallet bị trừ").

---

## 7. Universal Activity Event

Đây là **chìa khóa** để Loyalty / Recommendation / Risk / Analytics / CDP dùng chung 1 nguồn dữ liệu.

### 7.1 Schema chuẩn

```json
{
  "event_id": "uuid",
  "event_type": "ORDER_COMPLETED",
  "occurred_at": "ISO8601",
  "user_id": "uuid",
  "domain": "MARKETPLACE | DELIVERY_FOOD | DELIVERY_RIDE | FINTECH",
  "amount": { "value": 250000, "currency": "VND" },
  "context": {
    "order_id": "...",
    "seller_id": "...",
    "merchant_id": "...",
    "device": "ios",
    "location": { "lat": 10.78, "lng": 106.69 }
  },
  "trace_id": "..."
}
```

### 7.2 Topic

`super.activity.v1` — Kafka, retention 90 ngày, archive sang Data Lake (S3 + Parquet).

### 7.3 Consumer

| Consumer | Việc |
|---|---|
| `loyalty-service` | Earn point theo rule |
| `voucher-service` | Track usage cho campaign attribution |
| `recommendation-service` | Update user profile vector |
| `risk-service` | Pattern matching fraud |
| `cdp-service` | Build profile khách hàng 360° |
| `analytics` | Dashboard, KPI |

**Quy tắc:** mọi domain **bắt buộc** publish event chuẩn này khi business event xảy ra (order complete, trip complete, payment captured).

---

## 8. Customer Support

### 8.1 Entry point duy nhất

User vào "Hỗ trợ" → in-app chat. AI bot first → nếu không giải quyết → escalate human.

### 8.2 Context auto-attached

User mở chat từ màn hình "đơn #ABC123" → chat có context order ID tự động. Agent không phải hỏi lại.

### 8.3 SLA theo priority

| Priority | Khi nào | Respond | Resolve |
|---|---|---|---|
| **P0** | Tiền bị trừ không rõ | < 1h | < 4h |
| **P1** | Đơn không nhận được, payment fail | < 4h | < 24h |
| **P2** | Câu hỏi thường, voucher | < 24h | — |

### 8.4 Routing

- AI bot xử lý ~60% câu hỏi đơn giản (đơn ở đâu, hủy thế nào).
- Còn lại → routing theo category + load của agent + skill (vd issue payment → đội Fintech CS).

---

## 9. CDP & Personalization

**CDP** = Customer Data Platform. Gom mọi event của user vào 1 profile.

### 9.1 Use case

- "User thường đặt food trưa thứ 6" → 11h30 push gợi ý nhà hàng quen + voucher.
- "User chưa từng đặt ride" → cross-sell với voucher first-ride.

### 9.2 Stack đơn giản

| Phần | Tool |
|---|---|
| Event collector | Kafka + schema registry |
| Profile store | Postgres / ClickHouse |
| Feature store | Tecton / Feast (Phase 4) |
| Recommendation | Co-occurrence matrix → Phase 4 ML |
| Push schedule | Cron + rule engine |

### 9.3 Privacy

- NĐ 13/2023: user **opt-in** marketing.
- Có nút "Quyền của tôi" — xem dữ liệu, xóa, sửa.
- Audit log mọi access vào PII.
- DPO ký mọi data feature flag.

---

## 10. Anti-patterns Cross-cutting

- 🚧 **Mỗi app (Customer/Driver/Merchant) auth riêng** → user phải đăng ký 3 lần, nhập lại CCCD 3 lần.
- 🚧 **Hard-code voucher rule trong code** → marketing không tạo campaign mới được.
- 🚧 **Schema event mỗi domain khác nhau** → Loyalty/Risk phải viết 3 consumer.
- 🚧 **Blocking gửi notification trong API request** → API chậm. Phải async qua queue.
- 🚧 **Point cộng/trừ vào `balance` UPDATE** → race. Phải ledger append-only.
- 🚧 **Voucher quota: SELECT rồi UPDATE** → oversold. Atomic INCR Redis hoặc SQL `UPDATE ... WHERE used < quota`.
- 🚧 **Referral không có anti-abuse** → fraudster cày 100 account.
- 🚧 **CS không có context** → agent hỏi lại "đơn nào?" → user bực.
- 🚧 **Tier tính rolling realtime mỗi request** → O(n) full scan. Snapshot + cron daily.
- 🚧 **Push notification spam mọi nhóm** → user mute app.
- 🚧 **Voucher funding source = NULL** → không biết ai trả tiền → sai accounting.

---

## 11. Checkpoint

1. Vì sao Loyalty point dùng append-only ledger thay vì field `balance`?
2. Funding source của voucher có 3 loại — kể tên và ý nghĩa.
3. Race condition voucher quota giải bằng cách nào? Viết 1 câu SQL `UPDATE` đảm bảo atomic.
4. PKCE giải quyết vấn đề gì cho mobile? Vì sao không lưu `client_secret`?
5. Tier membership tính rolling 6 tháng — cách đúng để không O(n) mỗi request là gì?

**Mini-exercise:**
Thiết kế schema cho voucher có 4 funding source:
- `PLATFORM` (marketing tự trả)
- `SELLER` (seller tự bỏ tiền)
- `PARTNER` (vd Coca tài trợ)
- `LOYALTY` (đổi từ point user)

Hãy mô tả mỗi loại sẽ ảnh hưởng ledger ra sao khi user áp 30k voucher cho đơn 200k.

---

## 12. Glossary

| Thuật ngữ | Nghĩa |
|---|---|
| IDP | Identity Provider |
| OAuth2 | Protocol authorization |
| OIDC | OpenID Connect, authentication trên OAuth2 |
| JWT | JSON Web Token |
| PKCE | Proof Key for Code Exchange (cho mobile/public client) |
| Refresh Token Rotation | Mỗi refresh cấp token mới, revoke cũ |
| MFA | Multi-Factor Authentication |
| SSO | Single Sign-On |
| Scope | Phạm vi quyền của token |
| Loyalty point ledger | Mini-ledger cho point |
| Tier | Cấp thành viên |
| Voucher DSL | Ngôn ngữ JSON định nghĩa condition |
| Funding source | Bên trả tiền cho khoản giảm |
| Atomic INCR | Tăng atomic trong Redis |
| Adapter pattern | Mỗi channel có wrapper riêng |
| Throttle | Hạn chế tần suất |
| Quiet hours | Giờ không push |
| Universal Activity Event | Event schema chuẩn cross-domain |
| CDP | Customer Data Platform |
| DPO | Data Protection Officer (NĐ 13) |
| Opt-in | User chủ động bật |

---

➡️ **Quay lại:** [`README.md`](./README.md) — mục lục track.
