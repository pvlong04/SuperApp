# Use Cases — FinTech / Wallet Domain

> Đây là trụ **nhạy cảm nhất** — chịu giám sát NHNN, AML, NĐ 13/2023. Mọi use case dưới đây phải trace được đến **đúng 1 ledger entry** và pass compliance review.

---

## 1. Nguyên tắc bất di bất dịch

1. **Double-entry accounting.** Mỗi giao dịch = ≥ 2 journal entries. Tổng debit = tổng credit.
2. **Ledger là append-only.** Không UPDATE, không DELETE. Sửa = thêm reversing entry.
3. **Wallet balance KHÔNG lưu là field cộng/trừ.** Balance = derived view từ ledger (snapshot có thể, nhưng nguồn sự thật là ledger).
4. **Idempotency key bắt buộc** cho mọi API có side-effect (`Idempotency-Key` header).
5. **Mọi limit theo cấp KYC** (`wallet_limits` entity).
6. **Audit trail immutable.** Lưu tối thiểu 10 năm.
7. **Không bao giờ log raw card PAN, CVV, OTP, password.** Vi phạm = P0 incident.

---

## 2. Actors

| Actor | Mô tả |
|---|---|
| **Customer (Wallet Owner)** | End-user có ví |
| **Merchant** | Người nhận thanh toán |
| **Bank / PSP Partner** | VNPay, Napas, ngân hàng đối tác |
| **KYC Provider** | VNPT eKYC, FPT eKYC, Trusting Social... |
| **Risk / Fraud Engine** | Rule + ML scoring |
| **Compliance Officer** | Người duyệt giao dịch flagged |
| **Reconciliation Job** | T+1 batch |

---

## 3. Tiered KYC (cấp KYC theo limit)

| Cấp | Yêu cầu | Limit số dư | Limit / giao dịch | Limit / tháng |
|---|---|---|---|---|
| **L0 (chưa KYC)** | Số ĐT + OTP | 0 (read-only) | — | — |
| **L1** | CCCD + selfie (eKYC AI) | 20 triệu | 5 triệu | 100 triệu |
| **L2** | + Liveness + AML screening pass | 100 triệu | 20 triệu | 1 tỷ |
| **L3 (merchant/biz)** | + GPKD + bank account verification | Theo hợp đồng | Theo hợp đồng | Theo hợp đồng |

(Số liệu tham khảo, sẽ điều chỉnh theo NHNN.)

---

## 4. Danh mục Use Case

- UC-FT-01 — Tạo Wallet (auto)
- UC-FT-02 — eKYC nâng cấp cấp độ
- UC-FT-03 — Liên kết thẻ / tài khoản ngân hàng
- UC-FT-04 — Topup
- UC-FT-05 — **P2P Transfer** ⭐
- UC-FT-06 — **Pay Merchant (QR)** ⭐
- UC-FT-07 — Withdraw (rút về ngân hàng)
- UC-FT-08 — Bill / Phone topup
- UC-FT-09 — Refund (in từ Marketplace/Delivery)
- UC-FT-10 — BNPL — Phase 4
- UC-FT-11 — Saving / Earn — Phase 4
- UC-FT-12 — Merchant Settlement (Payout) — internal
- UC-FT-13 — Reconciliation (T+1) — internal
- UC-FT-14 — Dispute / Chargeback

---

## 5. Chi tiết Use Case ⭐

### UC-FT-05 — P2P Transfer

**Mục đích:** Customer A chuyển tiền sang Customer B trong cùng hệ thống.

**Precondition:**
- A và B đều có Wallet, KYC ≥ L1.
- A đủ số dư khả dụng.

**Main Flow:**

1. A vào tab Wallet → "Chuyển tiền" → nhập SĐT/QR/Tag của B.
2. Hệ thống resolve B → hiển thị tên (masked: "Nguyễn V*** A").
3. A nhập số tiền + lời nhắn → bấm "Tiếp tục".
4. Hệ thống check:
   - A đủ số dư.
   - A chưa vượt limit ngày/tháng.
   - Risk engine score giao dịch.
5. Hiển thị xác nhận → A nhập **PIN ví** (hoặc biometric).
6. Backend xử lý (atomic + idempotent):
   ```
   BEGIN TX (ledger DB)
     INSERT journal_entry (A_wallet, DR, amount, ref="P2P:tx_xxx")
     INSERT journal_entry (B_wallet, CR, amount, ref="P2P:tx_xxx")
   COMMIT
   ```
7. Publish `WalletTransferred` event.
8. Notification cho A + B.
9. Update derived balance snapshot (async OK).

**Alternate Flows:**

- A1. Resolve không tìm thấy B → "Người nhận không tồn tại".
- A2. Risk engine flag (số tiền lớn + lạ + new device) → require step-up auth (OTP qua SMS riêng) hoặc hold giao dịch chờ review.
- A3. A nhập sai PIN 3 lần → khóa Wallet 30 phút, gửi cảnh báo.
- A4. B Wallet đang bị suspend (AML) → giao dịch từ chối, lý do generic "không thể nhận tiền".
- A5. Lỗi DB sau khi A đã được hold tiền → reverse entry tự động trong < 60s.

**Business Rules:**
- BR-FT-05.1: Số tiền tối thiểu 10.000đ.
- BR-FT-05.2: Free fee cho user thường < 50tr/ngày, vượt thu 0.5%.
- BR-FT-05.3: Mọi transfer ≥ 20 triệu phải qua step-up auth.
- BR-FT-05.4: Sender + Receiver không được trong AML blacklist.
- BR-FT-05.5: Cùng cặp A→B > 10 lần/ngày → fraud flag.

**NFR:**
- p99 < 1s end-to-end.
- 100% pass reconciliation T+1.
- Zero data loss trên ledger (RPO = 0).

---

### UC-FT-06 — Pay Merchant qua QR

**Hai loại QR:**
- **VietQR (interoperable)** — dùng cho mọi ví/bank.
- **Internal QR (dynamic)** — chỉ trong app, có thêm metadata (orderId, voucher).

**Main Flow (Internal QR):**

1. Customer scan QR tại quầy merchant.
2. App decode → hiển thị: tên merchant, số tiền (hoặc nhập tay nếu QR động không có amount), voucher available.
3. Customer chọn payment source: Wallet / Card / BNPL.
4. Customer xác nhận → nhập PIN.
5. Backend:
   - Validate merchant active, KYC L3.
   - Risk check.
   - Ledger entries:
     ```
     DR customer_wallet, amount
     CR merchant_collection_account, amount * (1 - fee)
     CR platform_revenue_fee, amount * fee
     ```
   - Update order linkage nếu có.
6. Push notification cho merchant POS.
7. Show success screen có animation + biên lai số.

**Alt Flows:**
- A1. Card payment thay vì Wallet → flow ủy quyền PSP, ledger entry pending → confirm khi PSP capture.
- A2. Merchant không nhận giá tiền đó (POS reject) → reverse trong 10s.
- A3. Hết phiên scan (QR expired) → yêu cầu generate lại.

**Business Rules:**
- BR-FT-06.1: Mức phí cấu hình theo merchant tier (Free, Basic 0.5%, Premium 0.3%).
- BR-FT-06.2: Merchant tier dựa trên doanh thu tháng + KYB.
- BR-FT-06.3: Refund partial / full được, qua flow UC-FT-09.

---

### UC-FT-04 — Topup

**Nguồn topup:**
- Thẻ ATM nội địa (NaPas).
- Thẻ Visa / Master (3DS 2.0).
- Chuyển khoản qua VietQR.
- Bank Connect (open banking) — Phase 4.

**Flow card-based:**

1. Customer chọn "Nạp tiền" → nhập số tiền → chọn nguồn (card đã token, hoặc thêm mới).
2. Hệ thống tạo PaymentIntent → redirect ra PSP (web view).
3. Customer xác thực 3DS / OTP bank.
4. PSP callback `SUCCESS` → backend xử lý:
   - Ledger:
     ```
     DR psp_clearing_account, amount
     CR customer_wallet, amount
     ```
5. Hiển thị success.
6. T+1: reconcile với báo cáo PSP, nếu lệch → alert.

**Risk:**
- Topup card lần đầu > 5 triệu → step-up.
- Topup velocity > 10 lần/giờ → fraud flag.

---

### UC-FT-13 — Reconciliation T+1

**Thực hiện:** Job batch chạy 02:00 sáng hằng ngày.

**Input:**
- File báo cáo từ mỗi PSP / bank đối tác (CSV / API).
- Internal ledger entries của ngày T.

**Algorithm:**

1. Load tất cả `psp_transactions` ngày T (status SUCCESS).
2. Load tất cả `internal_ledger.psp_clearing_entries` ngày T.
3. So khớp theo `external_ref_id`.
4. Phân loại:
   - **Matched** — OK.
   - **Internal_only** — chúng ta ghi nhận nhưng PSP không có → có thể là timeout chưa rollback → mở case.
   - **External_only** — PSP báo có nhưng ta chưa ghi nhận → có thể callback bị miss → tự động trigger re-process.
   - **Amount_mismatch** — hiếm, escalate Compliance.
5. Sinh báo cáo + cập nhật dashboard.
6. Mọi discrepancy chưa giải quyết > 48h → P1 incident.

**NFR:**
- Hoàn thành trong 30 phút cho 1 triệu giao dịch.
- 99.99% match rate.

---

### UC-FT-12 — Merchant Settlement (Payout)

**Tần suất:** T+1 default; có thể chọn T+0 (phí 0.3%) hoặc T+7 (free).

**Flow:**
1. Mỗi sáng, job tổng hợp giao dịch của merchant ngày hôm trước.
2. Trừ phí, hoàn return, refund.
3. Tạo payout instruction → gửi bank đối tác (file SFTP hoặc API).
4. Nhận confirmation → cập nhật ledger:
   ```
   DR merchant_collection_account, payout_amount
   CR bank_clearing_account, payout_amount
   ```
5. Notification cho merchant với chi tiết breakdown.

**Business Rule:**
- Reserve 5% trong 30 ngày đầu cho merchant mới (chargeback buffer).
- Merchant bị flag risk → hold payout chờ review.

---

## 6. Transaction Schema (theo entity hiện tại)

> Hệ thống hiện tại dùng `wallet_transactions` (append-only) với `balance_after` cho mỗi entry.
> Không dùng full double-entry journal như mô hình lý tưởng — sẽ nâng cấp khi cần.

```
wallet_transactions (JPA entity: WalletTransaction)
├── id              BIGINT PK
├── wallet_id       BIGINT FK (wallets)
├── type            ENUM (TOPUP, PAYMENT, TRANSFER_OUT, TRANSFER_IN, WITHDRAW)
├── amount          DECIMAL
├── balance_after   DECIMAL
├── ref_type        VARCHAR (ORDER, RIDE, FOOD, P2P, TOPUP...)
├── ref_id          BIGINT
├── description     VARCHAR
├── created_at      TIMESTAMP
└── updated_at      TIMESTAMP

wallets (JPA entity: Wallet)
├── id              BIGINT PK
├── user_id         BIGINT FK (identity.users)
├── balance         DECIMAL
├── currency        VARCHAR
└── version         INT (@Version optimistic lock)

wallet_limits (JPA entity: WalletLimit)
├── id              BIGINT PK
├── kyc_tier        VARCHAR
├── daily_limit     DECIMAL
└── monthly_limit   DECIMAL

wallet_qr_tokens (JPA entity: WalletQrToken)
├── id              BIGINT PK
├── wallet_id       BIGINT FK
├── token           VARCHAR UK
├── amount          DECIMAL
└── expires_at      TIMESTAMP
```

> Chi tiết entity schema xem tại `04-domain-design/entities.md`.

---

## 7. Events (Spring ApplicationEvent)

> Hệ thống là **Modular Monolith** (1 Spring Boot app). KHÔNG dùng Kafka.

| Event | Publisher (module) | Listener (module) |
|---|---|---|
| WalletCreditedEvent | wallet | notification |
| WalletDebitedEvent | wallet | notification |
| TopupSucceededEvent | wallet | notification |
| PaymentCompletedEvent | payment | order/ride/food, notification |
| WebhookReceivedEvent | payment | payment (callback processing) |
| RefundExecutedEvent | payment | wallet, notification |
| KycApprovedEvent | user | wallet (update limits), notification |
| FraudFlaggedEvent | ai | admin (moderation), notification |

---

## 8. Risk & Fraud — Rule samples (Phase 1)

| Rule | Action |
|---|---|
| Topup > 50 triệu lần đầu | Step-up auth + delay 24h |
| 5 lần fail PIN trong 10 phút | Khóa Wallet 60 phút + alert |
| P2P từ user mới đăng ký (< 24h) sang user lạ > 5 triệu | Hold + manual review |
| Pattern velocity (>20 giao dịch/giờ) | Throttle + risk score |
| Đăng nhập từ 2 quốc gia trong 10 phút | Logout all sessions + force re-auth |

ML scoring (Phase 4+): graph-based + supervised + anomaly.

---

## 9. Modules liên quan (Modular Monolith)

> Tất cả là **modules trong cùng 1 Spring Boot app**.

| Module | Package | Trách nhiệm |
|---|---|---|
| `wallet` | `module.wallet` | Wallet, balance, transactions, QR, limits (4 entities) |
| `payment` | `module.payment` | Payment gateway, webhook, refund, bank accounts (7 entities) |
| `promotion` | `module.promotion` | Voucher, flash sale, loyalty points (9 entities) |
| `merchant` | `module.merchant` | Merchant payout settlement (4 entities) |
| `user` | `module.user` | KYC documents, profile (5 entities) |
| `ai` | `module.ai` | Fraud detection (FraudAlert, FraudFeatureLog) |
| `admin` | `module.admin` | Audit logs, moderation, settings (4 entities) |

Fraud detection hiện tại qua module `ai` (entity: `FraudAlert`, `FraudFeatureLog`).
Chi tiết entity schema xem tại `04-domain-design/entities.md`.

