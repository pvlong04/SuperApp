# Use Cases — Cross-Domain

> Use case **không thuộc riêng** domain nào — đây chính là **chất keo** tạo ra giá trị Super App. Mọi feature ở đây mục đích là **tăng cross-sell** giữa Marketplace ↔ Delivery ↔ FinTech.

---

## 1. Use Case Index

- UC-X-01 — Đăng ký + Onboarding 1 lần
- UC-X-02 — Single Sign-On giữa các app (Customer ↔ Merchant ↔ Driver)
- UC-X-03 — **Loyalty Point** thống nhất
- UC-X-04 — **Voucher / Promotion** dùng chéo
- UC-X-05 — Referral Program
- UC-X-06 — Membership Tier
- UC-X-07 — Notification Center
- UC-X-08 — Address Book dùng chung
- UC-X-09 — Personalization / Recommendation cross-domain
- UC-X-10 — Customer Support / Ticketing

---

## 2. UC-X-03 — Loyalty Point ⭐

**Mục đích:** Người dùng tiêu ở bất kỳ trụ nào đều được tích/đổi điểm chung.

**Quy tắc cơ bản (cấu hình được, không hard-code):**

| Hành động | Điểm tích |
|---|---|
| Marketplace: 1.000đ chi tiêu | 1 point |
| Delivery food: 1.000đ chi tiêu | 1 point |
| Delivery ride: 1.000đ chi tiêu | 2 points (boost) |
| Wallet QR pay: 1.000đ chi tiêu | 1 point |
| Topup lần đầu | 100 points |
| Referral thành công | 500 points |

**Đổi điểm:**
- 1 point = 1đ giảm trực tiếp khi checkout (mọi domain).
- Voucher đặc biệt: 1000 points = voucher 15.000đ Marketplace.
- Đổi quà thực tế tại "Reward Center".

**Flow tích điểm:**

1. Sau khi 1 đơn `COMPLETED` ở bất kỳ domain → publish event `OrderCompleted` (chuẩn schema chung).
2. `loyalty-service` consume event → tính điểm theo rule active.
3. Tạo `LoyaltyTransaction` (earn/redeem) — append-only như ledger.
4. Update balance derived view.
5. Push notification "Bạn vừa tích X điểm".

**Business Rules:**
- BR-X-03.1: Điểm hết hạn sau 12 tháng không phát sinh (cảnh báo trước 30 ngày).
- BR-X-03.2: Hủy đơn / refund → reverse điểm.
- BR-X-03.3: Tỷ giá tích / đổi có thể khác nhau theo tier.

---

## 3. UC-X-04 — Voucher / Promotion Engine

**Đặc tả:** Một engine duy nhất phục vụ 3 domain.

**Voucher có thuộc tính:**
- `code` (optional, nếu là public code).
- `target_domain` — `MP` / `DL_FOOD` / `DL_RIDE` / `FT` / `ALL`.
- `condition` — DSL JSON: min_order, first_time, specific_seller, time_of_day...
- `benefit` — flat / percent / cashback / free_ship.
- `quota` — global / per_user / per_day.
- `valid_window` — start + end.
- `funding_source` — platform / seller / partner (ai trả tiền).

**Use cases:**

- Voucher chéo: "Đặt food 100k tặng 30k voucher Marketplace" — giúp user thử trụ khác.
- Voucher Wallet: "Pay-with-Wallet được 10% cashback" — push user tiêu trong hệ.
- Voucher referral: như UC-X-05.

**Validation tại checkout:** một API duy nhất `POST /voucher/validate` được mọi domain gọi.

---

## 4. UC-X-05 — Referral Program

**Quy tắc mẫu:**
- Người giới thiệu (Referrer) nhận 50.000đ (vào Wallet) khi Referee:
  - Hoàn tất KYC L1, **và**
  - Có 1 giao dịch thực tế ≥ 50.000đ trong 30 ngày.
- Referee nhận voucher 50.000đ ngay khi đăng ký bằng code.

**Anti-abuse:**
- Cùng device fingerprint, IP, CCCD không hợp lệ → reject.
- Referrer không được vượt 50 referral / tháng (sales sẽ là kênh riêng).

---

## 5. UC-X-06 — Membership Tier

**4 cấp:** Bronze → Silver → Gold → Platinum.
**Xét theo:** Tổng chi tiêu rolling 6 tháng + tần suất.

**Quyền lợi gợi ý:**

| Tier | Quyền lợi |
|---|---|
| Bronze | Mặc định, không quyền lợi đặc biệt |
| Silver | +1.5x point Marketplace, free-ship 1 đơn/tháng |
| Gold | +2x point all, priority CS, free-ship 5 đơn/tháng, miễn phí rút Wallet 5 lần/tháng |
| Platinum | +3x point, dedicated CS line, ưu tiên matching driver, ưu đãi merchant partner |

---

## 6. UC-X-09 — Personalization cross-domain

**Use case:** Customer thường đặt food vào trưa thứ 6 → đẩy notification 11h30 với gợi ý nhà hàng quen + voucher.

**Hạ tầng cần:**
- Feature Store (offline + online).
- Event collector chuẩn schema CDP.
- Recommendation models theo trụ + cross-trụ.
- Privacy: tuân thủ NĐ 13/2023, user opt-out được.

> Chi tiết kiến trúc data đi vào `05-data-design/cdp.md`.

---

## 7. UC-X-10 — Customer Support

**Một entry point duy nhất:**
- In-app chat (AI bot first, escalate human).
- Ticket gắn với đơn / giao dịch — auto context.
- SLA theo tier user + loại issue.

**Phân loại ưu tiên:**
- P0: tiền bị trừ không rõ → < 1h respond, < 4h resolve.
- P1: đơn không nhận được → < 4h respond.
- P2: hỏi đáp chung → < 24h.

---

## 8. Event chuẩn chung — "Universal Activity"

Để Loyalty, Recommendation, Risk, Analytics đều dùng được, mọi domain publish 1 schema chuẩn:

```jsonc
{
  "event_id": "uuid",
  "event_type": "ORDER_COMPLETED | TRIP_COMPLETED | PAYMENT_CAPTURED | ...",
  "occurred_at": "2026-05-11T10:00:00+07:00",
  "user_id": "uuid",
  "domain": "MARKETPLACE | DELIVERY_FOOD | DELIVERY_RIDE | FINTECH",
  "amount": { "value": 250000, "currency": "VND" },
  "context": {
    "order_id": "...",
    "seller_id": "...",
    "merchant_id": "...",
    "device": "...",
    "location": { "lat": ..., "lng": ... }
  },
  "trace_id": "..."
}
```

Topic: `super.activity.v1` — Spring ApplicationEvent, archive sang Data Lake khi scale.

---

## 9. Modules liên quan (Modular Monolith)

> Tất cả là **modules trong cùng 1 Spring Boot app**.

| Module | Package | Vai trò |
|---|---|---|
| `identity` | `module.identity` | User account, RBAC, OAuth, 2FA (7 entities) |
| `session` | `module.session` | Login, refresh token, OTP, login attempts (4 entities) |
| `wallet` | `module.wallet` | Digital wallet, P2P transfer (4 entities) |
| `promotion` | `module.promotion` | Voucher engine, loyalty points, flash sale (9 entities) |
| `notification` | `module.notification` | Push/Email/SMS multi-channel (3 entities) |
| `chat` | `module.chat` | In-app chat, support (5 entities) |
| `ai` | `module.ai` | Chatbot, recommendations, fraud (6 entities) |
| `search` | `module.search` | FTS + Qdrant vector DB (2 entities) |

---

## 10. Tổng kết — Tại sao mục này quan trọng nhất

Một super app **không phải** là 3 app stacked vào nhau. Nó là **3 app chia sẻ chung kernel**:

```
                ┌─────────────────────────────┐
                │  Shared Kernel              │
                │  IAM • Wallet • Loyalty •   │
                │  Voucher • Notification •   │
                │  CDP                        │
                └──────────┬──────────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        ▼                  ▼                  ▼
   Marketplace         Delivery           FinTech
```

Nếu shared kernel yếu, super app trở thành "app + app + app" và **không có lợi thế cạnh tranh** so với việc dùng 3 app riêng. Mọi quyết định ưu tiên sau này phải hỏi: **"Cái này có làm shared kernel mạnh lên không?"**
