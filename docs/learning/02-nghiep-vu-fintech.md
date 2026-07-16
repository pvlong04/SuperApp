# 02 — Nghiệp vụ FinTech / Wallet

> Đọc xong file này, bạn hiểu: **ví điện tử khác tài khoản ngân hàng ra sao, sổ kế toán đôi hoạt động thế nào, KYC/PSP/Settlement/Reconciliation là gì, và vì sao Wallet là kernel của SuperApp**.

| Bạn sẽ hiểu | Map đến |
|---|---|
| Wallet là kernel | `00-overview.md` §7 |
| Ledger schema | `02-use-cases/fintech.md` §6 + `04-domain-design/entities.md` §B |
| KYC tier + limit | `02-use-cases/fintech.md` §3 |
| P2P / Topup / QR Pay | UC-FT-04, 05, 06 |
| Reconciliation | UC-FT-13 |
| Settlement | UC-FT-12 |
| Compliance VN | `01-business-requirements.md` §4.5 |

---

## 1. Vì sao Wallet là kernel của SuperApp?

Trong dự án này, **Wallet không phải feature** — Wallet là **kernel** (hạt nhân). Mọi flow thanh toán mặc định đi qua Wallet; chỉ khi user chủ động chọn mới fallback sang bank/card.

**Lý do kinh tế:**

| Lợi ích | Giải thích |
|---|---|
| Phí thanh toán nội bộ ~0% | Khi user A → user B trong cùng app, không qua PSP → tiết kiệm 1.5–2.5% cho mỗi giao dịch |
| Float (lợi tức số dư) | Tổng số dư user trong ví là khoản tiền tạm; có thể gửi ngân hàng kiếm lãi (theo luật, có hạn chế) |
| Loyalty stickiness | Có 500K trong ví → user khó rời app |
| Data flywheel | Mọi chi tiêu qua ví → biết user tiêu gì, khi nào, ở đâu → personalization |

**Hệ quả thiết kế:**

- Mọi đơn Marketplace, mọi chuyến Delivery đều **tự động default Wallet làm payment method**.
- Loyalty/Voucher đều có "+1% cashback khi pay-with-Wallet" để đẩy user dùng.
- Merchant nhận tiền vào tài khoản nội bộ trước, settle ra bank T+1.

---

## 2. Ví điện tử khác tài khoản ngân hàng ra sao?

| Khía cạnh | Tài khoản ngân hàng | Ví điện tử |
|---|---|---|
| Cơ quan quản lý | Ngân hàng Nhà nước (NHNN) trực tiếp | NHNN thông qua **license trung gian thanh toán** |
| Tiền user gửi | Là tiền gửi của NH, NH có thể cho vay lại | **Phải gửi 100% vào tài khoản đảm bảo** ở NH đối tác — không được cho vay |
| Lãi suất | Có (tiền gửi không kỳ hạn, tiết kiệm) | **Không trả lãi cho user** (luật) |
| Vốn pháp định | Lớn (vài nghìn tỷ) | **50 tỷ** với license trung gian thanh toán |
| Bảo hiểm tiền gửi | Có (BHTG) | Không (nhưng có tài khoản đảm bảo) |
| Giới hạn số dư | Không | Theo cấp KYC (xem §5) |

**Tại sao quan trọng?**
Khi chưa có license riêng (giai đoạn pilot Year 1), dự án **phải hợp tác white-label với 1 ví đã có license** (như VNPay-VietQR, ZaloPay enterprise, hoặc 1 bank). User cảm thấy như đang dùng "SuperApp Wallet" nhưng pháp lý là ví của partner. Đây là giả định trong `00-overview.md` §9.

---

## 3. Sổ cái kế toán đôi (Double-entry) — không code, chỉ khái niệm

Đây là **kỹ thuật kế toán** 500 năm tuổi (Luca Pacioli 1494) mà mọi hệ thống tài chính nghiêm túc đều dùng.

### 3.1 Quy tắc cơ bản

> **Mỗi giao dịch ghi ít nhất 2 bút toán (entries): tổng Debit (DR) = tổng Credit (CR).**

**Debit ≠ "trừ", Credit ≠ "cộng".** Đây là sai lầm số 1 của junior. Debit và Credit chỉ là **bên trái** và **bên phải** trong sổ kế toán. Việc số dư tăng hay giảm phụ thuộc vào **loại tài khoản**:

| Loại tài khoản | DR làm gì | CR làm gì |
|---|---|---|
| **Asset** (Tài sản — tiền mặt, phải thu) | ↑ tăng | ↓ giảm |
| **Liability** (Nợ phải trả — số dư ví user là nợ của ta với user!) | ↓ giảm | ↑ tăng |
| **Equity** (Vốn chủ) | ↓ giảm | ↑ tăng |
| **Revenue** (Doanh thu — phí thu được) | ↓ giảm | ↑ tăng |
| **Expense** (Chi phí) | ↑ tăng | ↓ giảm |

### 3.2 Một góc nhìn quan trọng

**Số dư ví của user là một LIABILITY của hệ thống.** Hệ thống nợ user số tiền đó — bất cứ lúc nào user yêu cầu, hệ thống phải trả lại (rút về NH).

→ Vì vậy account `CUSTOMER_WALLET` được phân loại **LIABILITY**. Khi user nạp 100k:
- Tài sản (tiền của hệ thống tại PSP) tăng 100k → **DR PSP_CLEARING**
- Nợ với user tăng 100k → **CR CUSTOMER_WALLET**

Tổng DR = Tổng CR = 100k. Sổ cân.

### 3.3 Ví dụ minh họa từng kịch bản

**Kịch bản 1: User nạp 500k từ thẻ Visa qua VNPay**

| Bút toán | Account | DR | CR |
|---|---|---|---|
| 1 | `psp_clearing_vnpay` (Asset) | 500,000 |  |
| 2 | `wallet:user-A` (Liability) |  | 500,000 |

Diễn giải: VNPay sẽ chuyển 500k vào tài khoản ta tại VNPay (tài sản tăng). Ta nợ user A số tiền tương đương (liability tăng).

**Kịch bản 2: A chuyển 100k cho B (P2P)**

| Bút toán | Account | DR | CR |
|---|---|---|---|
| 1 | `wallet:user-A` (Liability) | 100,000 |  |
| 2 | `wallet:user-B` (Liability) |  | 100,000 |

Diễn giải: Ta bớt nợ A 100k, tăng nợ B 100k. Tài sản thật của hệ thống **không đổi** — tiền vẫn nằm trong tài khoản đảm bảo tại NH, chỉ là sổ thay đổi.

**Kịch bản 3: A pay merchant 200k qua QR (phí 0.5%)**

| Bút toán | Account | DR | CR |
|---|---|---|---|
| 1 | `wallet:user-A` (Liability) | 200,000 |  |
| 2 | `merchant_collection:M1` (Liability) |  | 199,000 |
| 3 | `platform_revenue_fee` (Revenue) |  | 1,000 |

Diễn giải: Trừ nợ user 200k, tăng nợ với merchant 199k, ghi nhận doanh thu phí 1k. Tổng CR (199k+1k) = Tổng DR (200k).

**Kịch bản 4: Settle T+1 cho merchant (chuyển 199k vào NH merchant)**

| Bút toán | Account | DR | CR |
|---|---|---|---|
| 1 | `merchant_collection:M1` (Liability) | 199,000 |  |
| 2 | `bank_clearing` (Asset) |  | 199,000 |

Diễn giải: Hết nợ với merchant. Tài sản ở bank clearing giảm (vì đã chuyển ra ngoài).

**Kịch bản 5: User trả lại hàng → refund partial 50k (đã pay 200k qua ví)**

| Bút toán | Account | DR | CR |
|---|---|---|---|
| 1 | `merchant_collection:M1` (Liability) | 50,000 |  |
| 2 | `wallet:user-A` (Liability) |  | 50,000 |

Diễn giải: Bớt nợ merchant 50k, tăng nợ với user 50k.

### 3.4 Vì sao append-only?

> **Quy tắc bất di bất dịch: `journal_entries` KHÔNG được UPDATE, KHÔNG được DELETE.**

Sửa sai = **thêm bút toán đảo chiều** (reversing entry).

Vì sao? — 3 lý do:
1. **Audit**: NHNN, thuế có thể yêu cầu xem lịch sử nguyên gốc bất cứ lúc nào.
2. **Reconcile**: nếu UPDATE row cũ, recon T+1 sẽ thấy số liệu khác với báo cáo gửi NH ngày trước → nghi vấn gian lận.
3. **Bug forensic**: khi có sự cố, log thay đổi giúp tìm ra ai đã sửa lúc nào.

**Ví dụ sửa sai:** Nếu hôm qua ghi nhầm 100k cho B (đáng lẽ A), hôm nay:

| Bút toán | Account | DR | CR | Note |
|---|---|---|---|---|
| 3 (mới) | `wallet:user-B` | 100,000 |  | Reverse |
| 4 (mới) | `wallet:user-A` |  | 100,000 | Correct |

Không xóa bút toán 1 và 2 của hôm qua.

### 3.5 Balance: stored vs derived

| Cách | Cách lưu | Ưu | Nhược |
|---|---|---|---|
| **Stored** (cộng/trừ vào field `balance`) | `UPDATE wallets SET balance = balance + 100 WHERE id = ?` | Đọc nhanh | **Sai lệch dần** (lost update, race condition). Khó audit khi nghi ngờ. **KHÔNG DÙNG** |
| **Derived** ⭐ | Tính từ tổng các `journal_entries` của account | Luôn đúng, audit trace được | Đọc tốn (vài giây với 1M entries) |
| **Derived + Snapshot** ⭐⭐ | Tính derived, cache lại trong `balance_snapshots` | Đọc nhanh, luôn rebuild được | Phức tạp hơn |

**Cách dự án này dùng:** Derived + Snapshot. Snapshot tự rebuild nếu phát hiện inconsistent.

---

## 4. Idempotency — tại sao "POST /transfer" phải làm lại được mà không trùng

**Idempotency** = gọi cùng request nhiều lần cho cùng kết quả.

**Tình huống thực tế:**
- User nhấn "Chuyển tiền" → mất mạng → app retry sau 3s.
- Backend đã trừ tiền nhưng response không tới client → client gọi lại.

Nếu không idempotent: trừ 2 lần. Người dùng la làng. NHNN audit thấy 2 bút toán cùng nội dung → mất uy tín.

**Cách giải:** Client tạo `Idempotency-Key` (UUID v4) gửi trong header. Server:

1. Check Redis xem key đã thấy chưa.
2. Nếu chưa → lock key (SET NX, TTL 24h), xử lý transaction, lưu response.
3. Nếu đã thấy → trả lại response cũ (KHÔNG xử lý lại).
4. Nếu cùng key nhưng body khác (vd user đổi số tiền) → 409 `IDEMPOTENCY_KEY_CONFLICT`.

**Quy ước trong dự án:**
- TTL 24h.
- Mỗi key gắn với `(user_id, endpoint, body_hash, response_snapshot)`.
- Mọi POST có side-effect tiền/order **bắt buộc**: `/wallet/transfers`, `/wallet/topup/intents`, `/orders`, `/delivery/*/orders` (xem `api-catalog.md` §1.3).

---

## 5. KYC tiered — phân cấp định danh

KYC = Know Your Customer. AML = Anti-Money Laundering.

Theo Luật Phòng Chống Rửa Tiền 2022 + NĐ NHNN, mọi tài khoản ví **phải có cấp KYC**. Cấp càng cao → limit càng lớn.

| Cấp | Yêu cầu | Số dư max | TX max | Tháng max | Ai làm? |
|---|---|---|---|---|---|
| **L0** | SĐT + OTP | 0 (read-only) | — | — | Anyone, instant |
| **L1** | + CCCD + selfie eKYC AI | 20 triệu | 5 triệu | 100 triệu | Most user, 2 phút |
| **L2** | + Liveness check + AML screening | 100 triệu | 20 triệu | 1 tỷ | Power user, 10 phút |
| **L3 (merchant/biz)** | + GPKD + bank account verified | Theo hợp đồng | Theo hợp đồng | Theo hợp đồng | Merchant, manual 1-3 ngày |

> Số liệu tham khảo — sẽ điều chỉnh theo quy định NHNN từng thời kỳ.

**Quy trình eKYC L1 (~2 phút):**

```mermaid
sequenceDiagram
    actor U as User
    participant APP as Mobile App
    participant KYC as kyc-service
    participant PROV as VNPT eKYC (provider)

    U->>APP: Chụp CCCD mặt trước/sau
    U->>APP: Selfie + nháy mắt (liveness)
    APP->>KYC: POST /kyc/submit (upload tokens)
    KYC->>PROV: OCR CCCD + Face matching
    PROV-->>KYC: result + confidence score
    KYC->>KYC: AML check (blacklist NHNN)
    alt score > 0.85
        KYC-->>APP: APPROVED L1
        KYC->>KYC: publish fintech.kyc.level_changed.v1
    else 0.6 < score < 0.85
        KYC-->>APP: PENDING_REVIEW (chuyển admin)
    else
        KYC-->>APP: REJECTED + reason
    end
```

**eKYC provider VN:**
- VNPT eKYC (mạnh, giá trung)
- FPT.AI (giá tốt)
- Trusting Social (có thêm credit score)

---

## 6. PSP / Cổng thanh toán Việt Nam

**PSP** = Payment Service Provider — bên đứng giữa user, bank, và app.

| Bên | Vai trò |
|---|---|
| **User** | Có thẻ / tài khoản NH |
| **Issuer Bank** | NH phát hành thẻ (VCB, TCB, ...) |
| **Acquirer Bank** | NH nhận tiền của merchant |
| **PSP / Cổng** | Cầu nối giữa app và 2 bank trên, xử lý 3DS, lưu token thẻ |
| **Card Scheme** | Visa, Mastercard (international) hoặc Napas (nội địa) |

### 6.1 3 cổng chính ở VN

| Cổng | Vai trò trong dự án |
|---|---|
| **VNPay** | Cổng thanh toán thẻ ATM, Visa/Master, QR. Có sandbox dev. |
| **Napas** | Operator card scheme nội địa + **VietQR** (QR liên ngân hàng) + **Bank Connect** (open banking) |
| **VietQR** | Chuẩn QR liên thông; user scan QR của 1 bank thì mọi bank/ví đều pay được |

### 6.2 Luồng topup từ thẻ Visa qua VNPay

```mermaid
sequenceDiagram
    actor U as User
    participant APP as Mobile
    participant API as Backend
    participant VNP as VNPay
    participant BANK as Visa Bank

    U->>APP: Nạp 500k chọn thẻ Visa đã token
    APP->>API: POST /wallet/topup/intents (idempotency-key)
    API->>VNP: Create paymentUrl(intent, card_token)
    VNP-->>API: paymentUrl
    API-->>APP: paymentUrl + intent_id
    APP->>VNP: Mở WebView vnpay-3ds.com
    VNP->>BANK: 3DS Authorize
    BANK->>U: Nhập OTP
    U->>BANK: OTP
    BANK-->>VNP: SUCCESS
    VNP-->>APP: redirect superapp://callback?status=success
    VNP->>API: Webhook /webhooks/psp/vnpay (signed)
    API->>API: Verify signature + idempotent
    API->>API: Post ledger DR psp_clearing CR wallet
    API->>U: Push "Đã nạp 500k"
```

**Lưu ý quan trọng:**
- App **không bao giờ thấy số PAN raw** — gửi thẳng PAN tới VNPay JS SDK, nhận token, lưu token trong `card_tokens`.
- Webhook phải verify HMAC signature + IP allowlist của VNPay → tránh callback giả.
- Callback redirect (qua URL scheme `superapp://`) **không đáng tin** → sự thật là webhook server-to-server.

### 6.3 Khi nào dùng cổng nào?

| Use case | Cổng |
|---|---|
| Nạp tiền từ thẻ Visa/Master | VNPay |
| Nạp tiền từ thẻ ATM nội địa | VNPay hoặc Napas |
| QR trả tiền merchant liên ngân hàng | VietQR (Napas247) |
| QR nội bộ trong SuperApp (có metadata orderId) | QR động tự generate |
| Rút tiền về NH user | Napas Bank Connect hoặc qua bank đối tác |
| Bank Connect (open banking) | Napas (Phase 4) |

---

## 7. PCI DSS & Card Tokenization

**PCI DSS** = Payment Card Industry Data Security Standard. Tiêu chuẩn quốc tế bảo vệ dữ liệu thẻ.

**Có 4 cấp PCI DSS theo số giao dịch/năm.** Level 1 (cao nhất) yêu cầu audit độc lập 1 năm/lần, hệ thống cách ly hoàn toàn.

> Đối với dự án này — **tránh PCI DSS scope bằng tokenization**:
> - **Không bao giờ** lưu raw PAN (số thẻ), CVV, expiry, OTP trên hệ thống của ta.
> - Mobile gửi PAN trực tiếp đến PSP SDK → PSP trả về **token** (vd `tok_abc123`).
> - Hệ thống chỉ lưu **token + last4 + brand + exp_month + exp_year** trong bảng `card_tokens`.
> - Khi thanh toán → gửi `token` cho PSP, PSP gọi card scheme.

Vi phạm = **P0 incident**. Khoản phạt PCI có thể lên triệu USD.

---

## 8. Settlement T+1 — payout cho merchant

User pay merchant qua QR → tiền chưa đến tay merchant ngay, mà vào `merchant_collection` (liability của ta). Sáng hôm sau (T+1), batch payout tổng hợp và chuyển vào NH merchant.

**Vì sao không T+0?**
1. **Chargeback buffer**: nếu user khiếu nại "tôi không pay", ta có 24h để hold tiền.
2. **Reconcile**: phải đợi báo cáo từ PSP của ngày trước, đối khớp xong mới settle.
3. **Tối ưu phí**: gộp nhiều tx → 1 lần chuyển NH thay vì 1000 lần.
4. **Risk**: merchant mới (< 30 ngày) reserve 5% chống fraud.

**Tùy chọn:**
- T+0 (tức thì) — phí thêm 0.3%, chỉ merchant tier cao.
- T+1 (default) — free.
- T+7 (giữ tiền lâu hơn) — bonus 0.1% (Phase 4).

**Flow batch (chạy 02:00 sáng):**

```mermaid
flowchart LR
    A[Cron 02:00] --> B[Aggregate tx của merchant<br/>theo ngày T-1]
    B --> C[Trừ phí, hoàn return]
    C --> D[Áp reserve 5%<br/>nếu merchant mới]
    D --> E[Tạo settlement_batch]
    E --> F[Gửi file SFTP / API<br/>tới bank đối tác]
    F --> G[Nhận confirmation]
    G --> H[Post ledger:<br/>DR merchant_collection<br/>CR bank_clearing]
    H --> I[Notify merchant<br/>breakdown chi tiết]
```

---

## 9. Reconciliation T+1 — đối khớp với PSP

**Nguyên tắc:** mỗi ngày, mỗi PSP có một file/API báo cáo tất cả tx của ngày hôm trước. Ta phải đối khớp 100% với ledger nội bộ.

**4 loại discrepancy:**

| Loại | Nghĩa | Hành động |
|---|---|---|
| **Matched** | Cả 2 bên có, amount + ref khớp | OK, đánh dấu reconciled |
| **Internal-only** | Ta có ledger entry nhưng PSP không có | Có thể là timeout chưa rollback → tự động reverse hoặc mở case |
| **External-only** | PSP báo có nhưng ta chưa ghi nhận | Có thể callback bị miss → trigger re-process |
| **Amount mismatch** | Cả 2 có nhưng số tiền khác | Hiếm — escalate Compliance ngay |

**SLA:** mọi discrepancy phải resolve trong **48h** — quá là P1 incident.

**Quy trình:**

```mermaid
flowchart TD
    A[02:00 cron] --> B[Pull file PSP via SFTP/API]
    B --> C[Load internal ledger entries<br/>của ngày T-1]
    C --> D[Match theo external_ref_id]
    D --> E{Match?}
    E -->|Yes| F[Mark resolved]
    E -->|No| G[Phân loại 4 case]
    G --> H[Tạo reconciliation_records]
    H --> I[Internal-only? Try re-trigger / reverse]
    H --> J[External-only? Try fetch + process]
    H --> K[Amount mismatch?<br/>Alert Compliance P1]
    F --> L[Report dashboard]
    I --> L
    J --> L
    K --> L
```

---

## 10. Fraud — rule + ML

Phase 1: **rule-based** (đơn giản, dễ giải thích).
Phase 4+: thêm ML (graph + supervised + anomaly detection).

### 10.1 Một số rule mẫu

| Rule | Action |
|---|---|
| Topup > 50tr lần đầu | Step-up auth + delay 24h |
| 5 lần fail PIN trong 10 phút | Khóa Wallet 60 phút + alert |
| P2P từ user mới (<24h) sang user lạ > 5tr | Hold + manual review |
| Velocity > 20 tx/giờ | Throttle + risk score |
| Đăng nhập từ 2 quốc gia trong 10 phút | Logout all + force re-auth |
| Cùng cặp A→B > 10 lần/ngày | Fraud flag |

### 10.2 Risk score

Mỗi giao dịch cao rủi ro được tính `risk_score` (0..1) bằng:
- Velocity (số tx gần đây)
- New device / IP
- Geo mismatch
- Số tiền lớn bất thường
- Pattern A→B mới

Score > 0.7 → step-up auth (OTP riêng / biometric).
Score > 0.9 → hold + Compliance review.

### 10.3 Step-up auth là gì?

Khi rủi ro cao, hệ thống yêu cầu xác thực thêm:
- OTP SMS (chậm)
- TOTP (Google Authenticator)
- Biometric (FaceID / fingerprint)
- Trả lời câu hỏi (last 4 số CCCD,...)

---

## 11. Compliance Việt Nam — checklist nhanh

| Quy định | Ý nghĩa cho dự án |
|---|---|
| **NĐ 13/2023** (bảo vệ dữ liệu cá nhân) | Có DPO, user opt-in marketing, quyền xóa/sửa, báo cáo vi phạm trong 72h |
| **NĐ 53/2022** (lưu data trong VN) | PII (CCCD, KYC document) **phải** lưu DC trong VN; backup cross-region OK nhưng bản chính ở VN |
| **TT 78/2021** (hóa đơn điện tử) | Mọi giao dịch B2C có giá trị phải xuất e-invoice qua hệ thống TCT |
| **Luật PCRT 2022** (rửa tiền) | Báo cáo tx ≥ 400tr cho NHNN; KYC tier; AML screening |
| **NĐ 85/2016** (an toàn thông tin) | Hệ thống tài chính phải đạt cấp độ 3 (audit, pentest hằng năm) |
| **Giấy phép TGTT** | License Trung gian thanh toán NHNN — vốn pháp định 50 tỷ |
| **Đăng ký sàn TMĐT** | Bộ Công Thương (cho Marketplace) |

> **Nguyên tắc:** Compliance làm **từ Phase 1**, không để cuối. Mỗi feature FinTech phải có ý kiến Compliance Officer trước khi code.

---

## 12. Anti-patterns nghiệp vụ

- 🚧 **Cộng/trừ trực tiếp vào balance** trong bảng `wallets` → race condition, lost update. Bắt buộc qua journal entries.
- 🚧 **UPDATE journal_entries để sửa sai** → mất audit trail. Phải dùng reversing entry.
- 🚧 **Bỏ qua reconciliation** vì "PSP có sao, ta có vậy" → mai sau lệch số liệu nửa tháng không phát hiện.
- 🚧 **Log raw PAN/CVV/OTP** trong system log → vi phạm PCI DSS, P0 incident.
- 🚧 **Trả lời "ví" là tài sản của ta** trong report → sai luật, đó là liability với user.
- 🚧 **Cho user lên L1 KYC chỉ bằng SĐT** → vi phạm Luật PCRT, NHNN audit phạt.
- 🚧 **Không có idempotency cho P2P** → user spam click = trừ nhiều lần.
- 🚧 **Coi reconciliation chỉ là "đếm số dòng"** → phải match từng `external_ref_id` 1-1.
- 🚧 **Skip step-up auth cho tx lớn** vì "UX khó chịu" → P1 sau khi mất tiền.
- 🚧 **Settle T+0 mặc định** cho merchant mới → mất chargeback buffer.

---

## 13. Checkpoint

1. Vì sao `wallet:user-A` được phân loại **Liability** mà không phải Asset?
2. Viết ra 2 bút toán cho giao dịch "user A pay merchant M 100k qua QR với phí 0.3%".
3. KYC L2 khác L1 ở điểm gì? Hệ thống chặn gì nếu user L0 cố P2P transfer?
4. 4 loại discrepancy reconciliation là gì? Cái nào nghiêm trọng nhất?
5. Liệt kê 3 anti-pattern khi xử lý PAN.

**Mini-exercise:**
- Một order 300k được pay bằng Wallet. Sau đó user yêu cầu refund partial 100k (đã giao một phần). Viết tất cả journal entries cho:
  1. Khi pay ban đầu (chia hệ phí 0.5%).
  2. Khi refund.
- Tổng số bút toán mong đợi: 6 (3 cho pay + 3 cho refund, hoặc 2+2 nếu bỏ qua phí). Tự kiểm tra DR = CR.

---

## 14. Glossary

| Thuật ngữ | Nghĩa |
|---|---|
| Ledger | Sổ cái — nơi ghi mọi bút toán |
| Journal Entry | Bút toán — 1 dòng ghi nợ hoặc có |
| Transaction (logical) | Nhóm các bút toán cùng tx_id; đảm bảo DR=CR |
| DR / CR | Debit / Credit — không phải trừ/cộng |
| Asset / Liability / Equity / Revenue / Expense | 5 loại tài khoản kế toán |
| Posted | Bút toán đã ghi vào sổ chính thức |
| Reversing Entry | Bút toán đảo chiều để sửa sai |
| Append-only | Chỉ thêm, không sửa, không xóa |
| Idempotency | Gọi nhiều lần cho cùng kết quả |
| KYC / KYB | Know Your Customer / Business |
| AML | Anti-Money Laundering |
| eKYC | Electronic KYC — qua AI/OCR |
| Liveness | Kiểm tra người thật, không phải ảnh tĩnh |
| 3DS | 3D Secure — xác thực OTP/sinh trắc thẻ |
| PCI DSS | Tiêu chuẩn bảo mật thẻ thanh toán |
| PSP | Payment Service Provider |
| Acquirer / Issuer | NH nhận / phát hành thẻ |
| Settlement | Quy trình chuyển tiền cho merchant |
| Reconciliation | Đối khớp số liệu với PSP/bank |
| Chargeback | Khiếu nại đòi hoàn tiền từ phía bank |
| Float | Tiền tạm trong ví, có thể sinh lãi |
| TPV | Total Payment Volume |
| TGTT | Trung gian thanh toán (giấy phép NHNN) |
| DPO | Data Protection Officer (NĐ 13) |

---

➡️ **Tiếp theo:** [`03-nghiep-vu-marketplace.md`](./03-nghiep-vu-marketplace.md) — học trụ thứ 2 — Shopee-like.
