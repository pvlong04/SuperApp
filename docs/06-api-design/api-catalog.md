# API Catalog — SuperApp

> Danh sách đầy đủ endpoint REST / gRPC / WebSocket / Kafka topic của hệ thống, gom theo domain. Mỗi endpoint có: method + path, mô tả, auth, idempotency, request, response, error.

| Mục | Map đến |
|---|---|
| Quy ước chung (path, version, error) | §1 |
| IAM / Auth APIs | §2 |
| Wallet / FinTech APIs | §3 |
| Marketplace APIs | §4 |
| Delivery APIs | §5 |
| Cross-cutting APIs | §6 |
| Kafka topics (event API) | §7 |

---

## 1. Quy ước chung

### 1.1 Base URL

- External (Customer / Driver / Merchant): `https://api.superapp.vn`
- Admin: `https://admin-api.superapp.vn`
- Internal service-to-service: gRPC qua `*.svc.cluster.local` (mTLS Istio)

### 1.2 Versioning

- URL prefix: `/v1/...`
- Breaking change → bump `v2`, giữ song song `v1` ít nhất 6 tháng.

### 1.3 Header chung

| Header | Bắt buộc | Mục đích |
|---|---|---|
| `Authorization: Bearer <jwt>` | ✅ (trừ public) | Access token (15 phút TTL) |
| `X-Trace-Id` | optional | Generate nếu thiếu; propagate qua mọi service |
| `Idempotency-Key` | ⚠️ với mọi POST có side-effect tiền/order | UUID v4 do client tạo |
| `Accept-Language` | optional | `vi-VN` / `en-US` |
| `X-Device-Id` | ✅ với mobile | Device fingerprint |
| `X-Client-Version` | ✅ với mobile | vd `app=customer;v=1.2.3;os=ios18` |

### 1.4 Response chuẩn

**Success:**
```json
{
  "data": { ... },
  "meta": { "page": 1, "size": 20, "total": 100 }
}
```

**Error:**
```json
{
  "error": {
    "code": "WALLET_INSUFFICIENT_BALANCE",
    "message": "Số dư ví không đủ",
    "request_id": "uuid",
    "details": { ... }
  }
}
```

### 1.5 HTTP status convention

| Code | Khi dùng |
|---|---|
| 200 | OK |
| 201 | Created |
| 202 | Accepted (async job) |
| 204 | No content |
| 400 | Bad request (validation) |
| 401 | Unauthorized (token thiếu / sai) |
| 403 | Forbidden (đủ token nhưng không quyền) |
| 404 | Not found |
| 409 | Conflict (idempotency clash, optimistic lock) |
| 422 | Unprocessable (business rule fail) |
| 429 | Rate limit |
| 500 | Internal error |
| 503 | Service unavailable |

### 1.6 Pagination

- Cursor: `?cursor=<opaque>&size=20` (recommend cho list lớn)
- Offset: `?page=1&size=20` (chỉ với danh mục hữu hạn)

### 1.7 Bảng cột cho mỗi API

| Cột | Nghĩa |
|---|---|
| Method | HTTP verb |
| Path | URL |
| Auth | NONE / USER / DRIVER / SELLER / ADMIN |
| Idem | Yêu cầu `Idempotency-Key`? |
| Owner | Service chịu trách nhiệm |

---

## 2. IAM / Auth APIs

**Owner service:** `iam-service`

### 2.1 Đăng ký & đăng nhập

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/auth/register | Đăng ký bằng SĐT + OTP | NONE | ✅ |
| POST | /v1/auth/otp/request | Gửi OTP qua SMS | NONE | — |
| POST | /v1/auth/otp/verify | Xác thực OTP, trả về tokens | NONE | — |
| POST | /v1/auth/login | Đăng nhập SĐT/Email + password | NONE | — |
| POST | /v1/auth/oauth/{provider}/callback | Google/Apple/Facebook | NONE | — |
| POST | /v1/auth/refresh | Đổi refresh → access token mới | NONE (RT) | — |
| POST | /v1/auth/logout | Revoke session | USER | — |
| POST | /v1/auth/logout-all | Revoke mọi session | USER | — |

**Chi tiết: POST /v1/auth/register**

Request:
```json
{ "phone_e164": "+84901234567", "device_id": "...", "referrer_code": "ABC123" }
```
Response 201:
```json
{ "data": { "user_id": "uuid", "otp_session_id": "uuid", "next": "VERIFY_OTP" } }
```
Errors: `PHONE_INVALID`, `PHONE_ALREADY_REGISTERED`, `REFERRER_INVALID`.

**Chi tiết: POST /v1/auth/otp/verify**

Request:
```json
{ "otp_session_id": "uuid", "otp_code": "123456", "set_password": "Abc@1234" }
```
Response 200:
```json
{
  "data": {
    "access_token": "...",
    "refresh_token": "...",
    "expires_in": 900,
    "user": { "id": "...", "phone_e164": "..." }
  }
}
```
Errors: `OTP_INVALID`, `OTP_EXPIRED`, `OTP_TOO_MANY_ATTEMPTS`.

### 2.2 MFA

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| POST | /v1/auth/mfa/enroll | Bắt đầu MFA (TOTP/SMS/biometric) | USER |
| POST | /v1/auth/mfa/verify | Xác thực MFA challenge | USER (pre-mfa token) |
| POST | /v1/auth/mfa/disable | Tắt MFA (yêu cầu password) | USER |

### 2.3 User profile

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/users/me | Profile + KYC level |
| PUT | /v1/users/me | Update display_name, avatar, bio |
| PUT | /v1/users/me/password | Đổi password |
| POST | /v1/users/me/email | Thêm email + verify |
| GET | /v1/users/me/devices | Danh sách device |
| DELETE | /v1/users/me/devices/{id} | Revoke device |
| GET | /v1/users/me/addresses | List địa chỉ |
| POST | /v1/users/me/addresses | Thêm địa chỉ |
| PUT | /v1/users/me/addresses/{id} | Sửa |
| DELETE | /v1/users/me/addresses/{id} | Xóa |
| PUT | /v1/users/me/addresses/{id}/default | Đặt mặc định |

### 2.4 KYC

**Owner service:** `kyc-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/kyc/status | Cấp hiện tại + history | USER |
| POST | /v1/kyc/submit | Submit document để lên cấp | USER |
| POST | /v1/kyc/{id}/resubmit | Resubmit nếu reject | USER |
| GET | /v1/kyc/limits | Limit theo cấp hiện tại | USER |
| (Admin) POST | /v1/admin/kyc/{id}/approve | Manual approve | ADMIN |
| (Admin) POST | /v1/admin/kyc/{id}/reject | Manual reject | ADMIN |

**POST /v1/kyc/submit:**
```json
{
  "target_level": "L1",
  "id_type": "CCCD",
  "id_number": "0123...",
  "full_name": "Nguyễn Văn A",
  "dob": "1995-01-01",
  "address": "...",
  "selfie_upload_token": "s3://...",
  "document_upload_tokens": ["s3://..."]
}
```

---

## 3. Wallet / FinTech APIs

**Owner services:** `wallet-service`, `payment-service`, `card-service`, `bank-link-service`, `settlement-service`, `reconciliation-service`

### 3.1 Wallet

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| GET | /v1/wallet/balance | Số dư + limit còn lại | USER | — |
| POST | /v1/wallet/pin | Set PIN lần đầu | USER | — |
| PUT | /v1/wallet/pin | Đổi PIN (yêu cầu PIN cũ) | USER | — |
| POST | /v1/wallet/pin/verify | Xác thực PIN | USER | — |
| GET | /v1/wallet/transactions | Lịch sử giao dịch | USER | — |
| GET | /v1/wallet/transactions/{id} | Chi tiết 1 TX | USER | — |

### 3.2 Topup

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/wallet/topup/intents | Tạo PaymentIntent topup | USER | ✅ |
| POST | /v1/wallet/topup/intents/{id}/confirm | Confirm sau 3DS | USER | — |
| GET | /v1/wallet/topup/methods | Danh sách phương thức |USER | — |
| POST | /v1/webhooks/psp/{provider} | Callback từ PSP | SIGNATURE | — |

**POST /v1/wallet/topup/intents:**
```json
{
  "amount": 500000,
  "currency": "VND",
  "source": "CARD",
  "card_token_id": "uuid",
  "return_url": "superapp://topup/callback"
}
```
Response 201:
```json
{
  "data": {
    "intent_id": "uuid",
    "psp_redirect_url": "https://sandbox.vnpayment.vn/...",
    "expires_at": "2026-05-11T10:15:00+07:00"
  }
}
```

### 3.3 P2P Transfer

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| GET | /v1/wallet/resolve?phone={e164} | Tra cứu người nhận | USER | — |
| POST | /v1/wallet/transfers | Chuyển tiền P2P | USER | ✅ |
| GET | /v1/wallet/transfers/{id} | Chi tiết | USER | — |

**POST /v1/wallet/transfers:**
```json
{
  "recipient_user_id": "uuid",
  "amount": 100000,
  "currency": "VND",
  "message": "Trả tiền ăn",
  "pin": "******"
}
```
Response 201:
```json
{ "data": { "transaction_id": "uuid", "status": "POSTED", "posted_at": "..." } }
```
Errors:
- `WALLET_INSUFFICIENT_BALANCE`
- `WALLET_LIMIT_EXCEEDED`
- `WALLET_PIN_INVALID`
- `WALLET_PIN_LOCKED`
- `RECIPIENT_NOT_FOUND`
- `RECIPIENT_SUSPENDED`
- `FRAUD_HOLD` (kèm `step_up_required: true`)
- `IDEMPOTENCY_KEY_REPLAY` (200 với data cũ)

### 3.4 Pay merchant (QR)

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/wallet/pay/qr/decode | Decode QR string | USER | — |
| POST | /v1/wallet/pay/qr/confirm | Xác nhận thanh toán | USER | ✅ |
| POST | /v1/wallet/pay/order | Pay cho 1 order_id (MP/DL) | USER | ✅ |
| POST | /v1/wallet/pay/bill | Bill payment (điện, nước,...) | USER | ✅ |
| GET | /v1/wallet/billers | List biller (loại) | USER | — |
| POST | /v1/wallet/phone-topup | Nạp ĐT | USER | ✅ |

### 3.5 Withdraw

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/wallet/withdraws | Rút về NH đã link | USER | ✅ |
| GET | /v1/wallet/withdraws/{id} | Trạng thái rút | USER | — |

### 3.6 Card management

**Owner:** `card-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/cards | List card đã token | USER |
| POST | /v1/cards/tokenize/intents | Tạo phiên tokenize | USER |
| POST | /v1/cards/tokenize/confirm | Confirm token từ PSP | USER |
| DELETE | /v1/cards/{id} | Xóa token | USER |
| PUT | /v1/cards/{id}/default | Đặt mặc định | USER |

⚠️ **Backend KHÔNG nhận PAN raw**. Mobile chuyển trực tiếp PAN tới PSP, nhận token, gửi token cho ta.

### 3.7 Bank account linking

**Owner:** `bank-link-service`

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| GET | /v1/bank-accounts | List link | USER | — |
| GET | /v1/bank-accounts/supported-banks | Danh sách bank hỗ trợ | NONE | — |
| POST | /v1/bank-accounts | Bắt đầu link | USER | ✅ |
| POST | /v1/bank-accounts/{id}/verify | Verify micro-deposit / OTP NH | USER | — |
| DELETE | /v1/bank-accounts/{id} | Unlink | USER | — |

### 3.8 Refund

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/wallet/refunds | Trigger refund (internal call từ order/trip) | INTERNAL | ✅ |
| GET | /v1/wallet/refunds/{id} | Trạng thái | USER/INTERNAL | — |

### 3.9 Internal — Settlement & Reconciliation

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| POST | (internal gRPC) `payment.Authorize` | Authorize payment | mTLS |
| POST | (internal gRPC) `payment.Capture` | Capture | mTLS |
| POST | (internal gRPC) `wallet.Debit` | Trừ ví | mTLS |
| POST | (internal gRPC) `wallet.Credit` | Cộng ví | mTLS |
| POST | (internal gRPC) `ledger.Post` | Ghi journal entries (DR=CR check) | mTLS |
| POST | /v1/admin/settlement/runs | Trigger payout batch | ADMIN |
| GET | /v1/admin/settlement/runs/{id} | Trạng thái batch | ADMIN |
| GET | /v1/admin/reconciliation/{date} | Báo cáo recon | ADMIN |
| POST | /v1/admin/reconciliation/{id}/resolve | Resolve discrepancy | ADMIN |

### 3.10 Fraud / Risk

**Owner:** `risk-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| POST | (internal gRPC) `risk.ScoreTransaction` | Score 1 TX trước khi post | mTLS |
| GET | /v1/admin/fraud/cases | List case | ADMIN (Risk) |
| GET | /v1/admin/fraud/cases/{id} | Detail | ADMIN |
| POST | /v1/admin/fraud/cases/{id}/decide | Approve / reject | ADMIN |
| GET | /v1/admin/fraud/rules | List rule | ADMIN |
| POST | /v1/admin/fraud/rules | Tạo rule | ADMIN |
| PUT | /v1/admin/fraud/rules/{id} | Sửa rule (enable/disable) | ADMIN |

---

## 4. Marketplace APIs

**Owner services:** `catalog-service`, `inventory-service`, `cart-service`, `order-mp-service`, `pricing-mp-service`, `search-service`, `review-service`, `promotion-service`, `seller-service`

### 4.1 Catalog (public)

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/catalog/categories | Cây danh mục | NONE |
| GET | /v1/catalog/categories/{id} | Detail + sub | NONE |
| GET | /v1/catalog/products | List với filter | NONE |
| GET | /v1/catalog/products/{id} | Detail product | NONE |
| GET | /v1/catalog/products/{id}/variants | List variant | NONE |
| GET | /v1/catalog/products/{id}/reviews | Reviews | NONE |
| GET | /v1/catalog/products/{id}/qna | Q&A | NONE |
| GET | /v1/catalog/brands | List brand | NONE |
| GET | /v1/catalog/recommendations?type=for_you | Personalized | USER |

**GET /v1/catalog/products** query: `?category_id=&brand_id=&price_min=&price_max=&sort=newest|price_asc|price_desc|popular&cursor=`

### 4.2 Search

**Owner:** `search-service`

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/search/products?q= | Full-text + filter |
| GET | /v1/search/suggest?q= | Auto-complete (n-gram) |
| GET | /v1/search/trending | Top truy vấn |

Query: `?q=&filters=color:black,size:M&sort=relevance&cursor=`

### 4.3 Cart

**Owner:** `cart-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/carts/me | Giỏ hiện tại (multi-seller groups) | USER |
| POST | /v1/carts/me/items | Thêm item | USER |
| PATCH | /v1/carts/me/items/{itemId} | Đổi qty | USER |
| DELETE | /v1/carts/me/items/{itemId} | Xóa item | USER |
| DELETE | /v1/carts/me | Clear | USER |
| POST | /v1/carts/me/quote | Quote total (chưa đặt) | USER |

### 4.4 Order (Customer)

**Owner:** `order-mp-service`

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/orders | **Place order (saga)** | USER | ✅ |
| GET | /v1/orders | List | USER | — |
| GET | /v1/orders/{id} | Detail + timeline | USER | — |
| POST | /v1/orders/{id}/cancel | Hủy | USER | — |
| POST | /v1/orders/{id}/return-requests | Yêu cầu trả hàng | USER | ✅ |
| GET | /v1/orders/{id}/shipment | Tracking | USER | — |
| POST | /v1/orders/{id}/confirm-received | Customer xác nhận đã nhận | USER | — |
| POST | /v1/orders/{id}/reviews | Đánh giá | USER | — |

**POST /v1/orders:**
```json
{
  "items": [
    { "variant_id": "uuid", "qty": 2 }
  ],
  "address_id": "uuid",
  "voucher_codes": ["SUPER15"],
  "payment_method": "WALLET",
  "card_token_id": null,
  "shipping_preference": "STANDARD",
  "notes_per_seller": { "seller_uuid": "Giao buổi tối" }
}
```
Response 201:
```json
{
  "data": {
    "orders": [
      { "id": "uuid", "seller_id": "...", "total": 250000, "status": "PENDING_CONFIRM" }
    ],
    "payment": { "intent_id": "uuid", "status": "AUTHORIZED" }
  }
}
```
Errors:
- `CART_EMPTY`
- `INVENTORY_INSUFFICIENT`
- `VOUCHER_INVALID`
- `PAYMENT_DECLINED`
- `WALLET_INSUFFICIENT_BALANCE`
- `ADDRESS_OUT_OF_SERVICE_AREA`

### 4.5 Return / Refund

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/return-requests | List của tôi |
| GET | /v1/return-requests/{id} | Detail |
| POST | /v1/return-requests/{id}/messages | Gửi tin nhắn với seller |
| (Seller) POST | /v1/seller/return-requests/{id}/decide | Approve/Reject |
| (Admin) POST | /v1/admin/return-requests/{id}/decide | Escalation |

### 4.6 Seller — Onboarding & KYB

**Owner:** `seller-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| POST | /v1/sellers/register | Bắt đầu đăng ký | USER |
| GET | /v1/sellers/me | Profile + KYB status | SELLER |
| PUT | /v1/sellers/me | Update shop info | SELLER |
| POST | /v1/sellers/me/kyb | Submit KYB | SELLER |
| GET | /v1/sellers/me/payout-config | Bank để nhận payout | SELLER |
| PUT | /v1/sellers/me/payout-config | Update bank link | SELLER |

### 4.7 Seller — Catalog management

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/seller/products | List sản phẩm của tôi |
| POST | /v1/seller/products | Tạo sản phẩm (DRAFT) |
| GET | /v1/seller/products/{id} | Detail |
| PUT | /v1/seller/products/{id} | Sửa |
| DELETE | /v1/seller/products/{id} | Xóa (nếu DRAFT) |
| POST | /v1/seller/products/{id}/submit | Submit duyệt |
| POST | /v1/seller/products/{id}/unpublish | Tạm dừng |
| POST | /v1/seller/products/{id}/variants | Thêm variant |
| PUT | /v1/seller/products/{id}/variants/{vid} | Sửa variant |
| POST | /v1/seller/products/{id}/images | Upload image |

### 4.8 Seller — Inventory

**Owner:** `inventory-service`

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/seller/warehouses | List kho |
| POST | /v1/seller/warehouses | Tạo kho |
| GET | /v1/seller/inventories | Tồn kho per variant per warehouse |
| PUT | /v1/seller/inventories/{variantId}/{warehouseId} | Update tồn |
| POST | /v1/seller/inventories/bulk | Bulk update (CSV) |

### 4.9 Seller — Order fulfillment

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/seller/orders | List đơn nhận |
| GET | /v1/seller/orders/{id} | Detail |
| POST | /v1/seller/orders/{id}/confirm | Xác nhận có hàng |
| POST | /v1/seller/orders/{id}/pack | Đã đóng gói |
| POST | /v1/seller/orders/{id}/ready-for-pickup | Sẵn sàng giao shipper |
| POST | /v1/seller/orders/{id}/cancel | Hủy (vd hết hàng) |
| GET | /v1/seller/payouts | Lịch sử payout |
| GET | /v1/seller/payouts/{id} | Detail breakdown |

### 4.10 Seller — Promotion

**Owner:** `promotion-service`

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/seller/vouchers | Voucher do seller phát hành |
| POST | /v1/seller/vouchers | Tạo voucher (funding=SELLER) |
| PUT | /v1/seller/vouchers/{id} | Update / pause |
| POST | /v1/seller/flash-sales | Đăng ký flash sale |
| GET | /v1/seller/marketing/stats | KPI bán hàng |

### 4.11 Admin — Marketplace

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/admin/products/pending | List chờ duyệt |
| POST | /v1/admin/products/{id}/approve | Duyệt |
| POST | /v1/admin/products/{id}/reject | Từ chối |
| GET | /v1/admin/sellers/pending | Seller chờ KYB |
| POST | /v1/admin/sellers/{id}/approve | Duyệt KYB |
| POST | /v1/admin/sellers/{id}/suspend | Tạm khóa |
| GET | /v1/admin/disputes | Dispute mở |
| POST | /v1/admin/disputes/{id}/decide | Quyết định |
| GET | /v1/admin/categories | Quản lý cây danh mục |
| POST | /v1/admin/categories | Thêm |

---

## 5. Delivery APIs

**Owner services:** `trip-service`, `dispatch-service`, `pricing-fare-service`, `driver-service`, `restaurant-service`, `geo-service`, `location-stream-service`, `tracking-service`

### 5.1 Food order (Customer)

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| GET | /v1/delivery/food/restaurants?near=lat,lng&radius=5000 | List nhà hàng gần | USER | — |
| GET | /v1/delivery/food/restaurants/{id} | Detail |USER | — |
| GET | /v1/delivery/food/restaurants/{id}/menu | Menu | USER | — |
| POST | /v1/delivery/food/quote | Quote phí ship + ETA | USER | — |
| POST | /v1/delivery/food/orders | Đặt food order | USER | ✅ |
| GET | /v1/delivery/food/orders | Lịch sử | USER | — |
| GET | /v1/delivery/food/orders/{id} | Detail | USER | — |
| POST | /v1/delivery/food/orders/{id}/cancel | Hủy | USER | — |
| POST | /v1/delivery/food/orders/{id}/tip | Tip driver | USER | ✅ |

**POST /v1/delivery/food/orders:**
```json
{
  "restaurant_id": "uuid",
  "items": [{ "menu_item_id": "uuid", "qty": 2, "options": {} }],
  "delivery_address_id": "uuid",
  "voucher_codes": ["FREESHIP30"],
  "payment_method": "WALLET",
  "notes": "Không hành"
}
```

### 5.2 Ride (Customer)

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/delivery/ride/quotes | Quote nhiều service type | USER | — |
| POST | /v1/delivery/ride/requests | Đặt xe | USER | ✅ |
| GET | /v1/delivery/ride/trips/{id} | Detail | USER | — |
| POST | /v1/delivery/ride/trips/{id}/cancel | Hủy | USER | — |

**POST /v1/delivery/ride/quotes:**
```json
{
  "pickup": { "lat": 10.776, "lng": 106.700 },
  "drop": { "lat": 10.798, "lng": 106.654 }
}
```
Response:
```json
{
  "data": {
    "quotes": [
      { "service_type": "RIDE_BIKE", "fare": 28000, "eta_min": 5, "surge": 1.0 },
      { "service_type": "RIDE_CAR4", "fare": 65000, "eta_min": 7, "surge": 1.2 }
    ],
    "quote_expires_at": "..."
  }
}
```

### 5.3 Parcel

| Method | Path | Mô tả | Auth | Idem |
|---|---|---|---|---|
| POST | /v1/delivery/parcel/quotes | Quote | USER | — |
| POST | /v1/delivery/parcel/requests | Tạo đơn parcel | USER | ✅ |
| GET | /v1/delivery/parcel/{id} | Detail | USER | — |
| POST | /v1/delivery/parcel/{id}/cancel | Hủy | USER | — |

### 5.4 Tracking & Chat

| Method | Path | Mô tả |
|---|---|---|
| WS | /v1/ws/delivery/tracking/{tripId} | Real-time location + status |
| GET | /v1/delivery/trips/{id}/messages | Chat history |
| POST | /v1/delivery/trips/{id}/messages | Gửi tin nhắn (proxy ẩn danh) |
| POST | /v1/delivery/trips/{id}/call | Initiate masked call |

**WebSocket payload:**
```json
{
  "type": "DRIVER_LOCATION",
  "driver_lat": 10.78, "driver_lng": 106.69,
  "eta_min": 3,
  "trip_status": "DRIVER_ARRIVING"
}
```

### 5.5 Rating

| Method | Path | Mô tả |
|---|---|---|
| POST | /v1/delivery/ratings/driver | Rate driver |
| POST | /v1/delivery/ratings/restaurant | Rate restaurant |

### 5.6 Driver app

**Owner:** `driver-service`, `trip-service`, `dispatch-service`, `location-stream-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| POST | /v1/driver/register | Đăng ký driver | USER |
| POST | /v1/driver/documents | Upload giấy tờ | USER |
| GET | /v1/driver/me | Profile + stats | DRIVER |
| PUT | /v1/driver/status | ONLINE/OFFLINE/BREAK | DRIVER |
| POST | /v1/driver/locations | Stream location (HTTP batch) | DRIVER |
| WS | /v1/ws/driver/dispatch | Receive offer in real-time | DRIVER |
| POST | /v1/driver/offers/{id}/accept | Accept offer | DRIVER |
| POST | /v1/driver/offers/{id}/reject | Reject offer | DRIVER |
| POST | /v1/driver/trips/{id}/arrive-pickup | Đã tới pickup | DRIVER |
| POST | /v1/driver/trips/{id}/start | Bắt đầu chuyến | DRIVER |
| POST | /v1/driver/trips/{id}/complete | Hoàn tất | DRIVER |
| POST | /v1/driver/trips/{id}/report-issue | Báo sự cố | DRIVER |
| GET | /v1/driver/earnings | Thu nhập | DRIVER |
| GET | /v1/driver/earnings/{date} | Detail ngày | DRIVER |

**POST /v1/driver/locations (batch):**
```json
{
  "samples": [
    { "lat": 10.78, "lng": 106.69, "recorded_at": "...", "speed_kmh": 25, "heading_deg": 90 }
  ]
}
```
Idem: KHÔNG (chấp nhận lỗi nhỏ, ưu tiên throughput).

### 5.7 Restaurant portal

**Owner:** `restaurant-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| POST | /v1/restaurant/register | Đăng ký | USER |
| GET | /v1/restaurant/me | Profile | RESTAURANT |
| PUT | /v1/restaurant/me | Update | RESTAURANT |
| PUT | /v1/restaurant/me/online | Toggle ON/OFF | RESTAURANT |
| GET | /v1/restaurant/me/menus | List menu | RESTAURANT |
| POST | /v1/restaurant/me/menus | Tạo menu | RESTAURANT |
| POST | /v1/restaurant/me/menus/{mid}/items | Thêm món | RESTAURANT |
| PUT | /v1/restaurant/me/menus/{mid}/items/{iid} | Sửa món |RESTAURANT |
| PUT | /v1/restaurant/me/menus/{mid}/items/{iid}/availability | Bật/tắt món | RESTAURANT |
| GET | /v1/restaurant/me/orders | Đơn nhận | RESTAURANT |
| POST | /v1/restaurant/me/orders/{id}/accept | Accept (60s) | RESTAURANT |
| POST | /v1/restaurant/me/orders/{id}/reject | Reject | RESTAURANT |
| POST | /v1/restaurant/me/orders/{id}/ready | Đã sẵn sàng pickup | RESTAURANT |
| GET | /v1/restaurant/me/payouts | Payout history | RESTAURANT |

### 5.8 Admin — Delivery

| Method | Path | Mô tả |
|---|---|---|
| GET | /v1/admin/delivery/zones | List zone |
| POST | /v1/admin/delivery/zones | Tạo zone (polygon) |
| GET | /v1/admin/delivery/surge | Surge hiện tại theo zone |
| PUT | /v1/admin/delivery/surge/{zoneId} | Override surge thủ công |
| GET | /v1/admin/delivery/fare-configs | List config |
| POST | /v1/admin/delivery/fare-configs | Tạo phiên bản |
| GET | /v1/admin/delivery/dispatch/monitor | Dashboard real-time |
| GET | /v1/admin/delivery/drivers/pending | KYC driver chờ duyệt |
| POST | /v1/admin/delivery/drivers/{id}/approve | Duyệt driver |
| POST | /v1/admin/delivery/drivers/{id}/suspend | Đình chỉ |

### 5.9 Internal gRPC (dispatch + geo)

| Service / Method | Mô tả |
|---|---|
| `dispatch.FindCandidates(orderId)` | Tìm K driver phù hợp |
| `dispatch.OfferDriver(driverId, orderId)` | Push offer (qua WS service) |
| `dispatch.OnAccept` / `OnReject` | Driver response |
| `geo.GetEta(origin, dest)` | ETA |
| `geo.GetRoute(origin, dest)` | Route polyline |
| `geo.GeocodeAddress(text)` | Address → lat/lng |
| `pricing.QuoteFare(serviceType, distance, surge)` | Fare quote |
| `pricing.GetSurge(zoneId, serviceType)` | Get surge multiplier |

---

## 6. Cross-cutting APIs

### 6.1 Voucher

**Owner:** `promotion-service` (cross-domain)

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/vouchers/me | Voucher tôi có | USER |
| POST | /v1/vouchers/redeem-code | Đổi point lấy code / claim public code | USER |
| POST | /v1/vouchers/validate | **Validate 1 voucher cho 1 cart/order** (internal call từ MP/DL) | USER/INTERNAL |
| POST | /v1/vouchers/apply | Lock voucher cho 1 order (atomic INCR quota) | INTERNAL |
| POST | /v1/vouchers/revert | Trả lại quota nếu order cancel | INTERNAL |

**POST /v1/vouchers/validate:**
```json
{
  "code": "SUPER15",
  "domain": "MP",
  "user_id": "uuid",
  "context": {
    "subtotal": 200000,
    "items": [{ "seller_id": "...", "amount": 100000 }],
    "first_time_in_domain": false
  }
}
```
Response:
```json
{
  "data": {
    "valid": true,
    "discount": 30000,
    "benefit_type": "FLAT",
    "funding_source": "PLATFORM"
  }
}
```

### 6.2 Loyalty

**Owner:** `loyalty-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/loyalty/balance | Point + tier | USER |
| GET | /v1/loyalty/transactions | History earn/redeem | USER |
| GET | /v1/loyalty/tier | Tier + perks + threshold | USER |
| POST | /v1/loyalty/redeem | Đổi point → voucher | USER |
| GET | /v1/loyalty/redeem-options | Catalog đổi quà | USER |

### 6.3 Referral

**Owner:** `referral-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/referrals/me/code | Code của tôi | USER |
| GET | /v1/referrals/me/history | List người đã giới thiệu | USER |
| POST | /v1/referrals/attribute | Gắn code khi đăng ký | INTERNAL |

### 6.4 Notification

**Owner:** `notification-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/notifications | In-app inbox | USER |
| GET | /v1/notifications/{id} | Detail | USER |
| POST | /v1/notifications/{id}/read | Mark read | USER |
| POST | /v1/notifications/devices | Đăng ký FCM/APNs token | USER |
| DELETE | /v1/notifications/devices/{id} | Hủy đăng ký | USER |
| GET | /v1/notifications/preferences | Get pref | USER |
| PUT | /v1/notifications/preferences | Update pref (channel on/off) | USER |
| POST | (internal gRPC) `notification.Send` | Internal call | mTLS |

### 6.5 Support

**Owner:** `support-service`

| Method | Path | Mô tả | Auth |
|---|---|---|---|
| GET | /v1/support/tickets | List ticket | USER |
| POST | /v1/support/tickets | Tạo ticket | USER |
| GET | /v1/support/tickets/{id} | Detail | USER |
| POST | /v1/support/tickets/{id}/messages | Gửi tin nhắn | USER |
| WS | /v1/ws/support/{ticketId} | Real-time chat | USER |
| (Admin) GET | /v1/admin/support/tickets | List all | ADMIN |
| (Admin) POST | /v1/admin/support/tickets/{id}/assign | Assign cho agent | ADMIN |
| (Admin) POST | /v1/admin/support/tickets/{id}/resolve | Close ticket | ADMIN |

### 6.6 CDP / Personalization (internal)

| Method | Path | Mô tả |
|---|---|---|
| POST | (internal Kafka publish) `super.activity.v1` | Mọi domain publish event |
| GET | /v1/me/personalization/feed | Feed cá nhân hóa |
| GET | /v1/me/personalization/notifications | Gợi ý push thời điểm |

### 6.7 Admin (chung)

| Method | Path | Mô tả |
|---|---|---|
| POST | /v1/admin/auth/login | Admin login (kèm MFA) |
| GET | /v1/admin/users | Search user |
| GET | /v1/admin/users/{id} | Profile + KYC + risk |
| POST | /v1/admin/users/{id}/suspend | Tạm khóa |
| POST | /v1/admin/users/{id}/wallet/freeze | Đóng băng ví |
| GET | /v1/admin/audit-logs | Audit log tìm kiếm |
| GET | /v1/admin/dashboards/{name} | Dashboard tổng hợp |

---

## 7. Kafka Topics (event API)

> Đây là *contract event* giữa các service. Mọi schema phải versioned (vd suffix `.v1`). Schema lưu trong Schema Registry (Confluent / Apicurio).

### 7.1 FinTech topics

| Topic | Producer | Consumer chính | Schema chính |
|---|---|---|---|
| `fintech.wallet.created.v1` | wallet-service | iam, notification, cdp | `{user_id, account_id, occurred_at}` |
| `fintech.wallet.debited.v1` | wallet-service | notification, cdp | `{user_id, tx_id, amount, balance_after}` |
| `fintech.wallet.credited.v1` | wallet-service | notification, cdp | tương tự |
| `fintech.topup.succeeded.v1` | payment-service | wallet, loyalty, cdp | `{user_id, tx_id, amount, source}` |
| `fintech.topup.failed.v1` | payment-service | notification | |
| `fintech.payment.authorized.v1` | payment-service | order-mp, trip | `{intent_id, ref_type, ref_id, amount}` |
| `fintech.payment.captured.v1` | payment-service | order-mp, trip, settlement | |
| `fintech.payment.failed.v1` | payment-service | order-mp, trip | |
| `fintech.refund.executed.v1` | payment-service | order-mp, trip, loyalty | |
| `fintech.kyc.level_changed.v1` | kyc-service | wallet, limit, notification | `{user_id, old_level, new_level}` |
| `fintech.fraud.flagged.v1` | risk-service | compliance-console | |
| `fintech.settlement.completed.v1` | settlement-service | seller, restaurant, notification | |

### 7.2 Marketplace topics

| Topic | Producer | Consumer chính |
|---|---|---|
| `marketplace.order.placed.v1` | order-mp | notification, loyalty, analytics |
| `marketplace.order.confirmed.v1` | order-mp | notification, inventory |
| `marketplace.order.shipped.v1` | order-mp | notification, delivery |
| `marketplace.order.delivered.v1` | order-mp | notification, loyalty, settlement |
| `marketplace.order.cancelled.v1` | order-mp | wallet (refund), inventory, loyalty |
| `marketplace.order.refunded.v1` | order-mp | wallet, loyalty, analytics |
| `marketplace.inventory.reserved.v1` | inventory | order-mp |
| `marketplace.inventory.released.v1` | inventory | — |
| `marketplace.product.published.v1` | catalog | search, recommendation |
| `marketplace.seller.approved.v1` | seller | notification, settlement |
| `marketplace.return.requested.v1` | order-mp | notification, seller |
| `marketplace.return.refunded.v1` | order-mp | wallet, loyalty |

### 7.3 Delivery topics

| Topic | Producer | Consumer |
|---|---|---|
| `delivery.food.created.v1` | trip-service | dispatch, notification, restaurant |
| `delivery.ride.requested.v1` | trip-service | dispatch, notification |
| `delivery.parcel.requested.v1` | trip-service | dispatch, notification |
| `delivery.driver.online.v1` | driver-service | dispatch |
| `delivery.driver.offline.v1` | driver-service | dispatch |
| `delivery.driver.location.v1` | location-stream-service | dispatch, tracking |
| `delivery.driver.assigned.v1` | dispatch | trip-service, notification, tracking |
| `delivery.trip.started.v1` | trip-service | tracking, notification |
| `delivery.trip.completed.v1` | trip-service | payment, loyalty, analytics, settlement |
| `delivery.trip.cancelled.v1` | trip-service | dispatch, wallet (refund), loyalty |
| `delivery.surge.changed.v1` | pricing-fare-service | trip, customer mobile (push update quote) |
| `delivery.tip.added.v1` | trip-service | wallet, driver, notification |

### 7.4 Cross-domain topics

| Topic | Producer | Consumer |
|---|---|---|
| `super.activity.v1` ⭐ | **mọi domain** | loyalty, voucher, recommendation, risk, cdp, analytics |
| `loyalty.earned.v1` | loyalty | notification |
| `loyalty.redeemed.v1` | loyalty | notification |
| `loyalty.tier.changed.v1` | loyalty | notification, promotion |
| `voucher.issued.v1` | promotion | notification |
| `voucher.redeemed.v1` | promotion | analytics |
| `voucher.reverted.v1` | promotion | analytics |
| `notification.sent.v1` | notification | analytics |
| `referral.qualified.v1` | referral | wallet (reward), notification |
| `support.ticket.created.v1` | support | notification, agent-routing |

### 7.5 Schema cho `super.activity.v1` (chuẩn)

```json
{
  "event_id": "uuid",
  "event_type": "ORDER_COMPLETED",
  "occurred_at": "2026-05-11T10:00:00+07:00",
  "user_id": "uuid",
  "domain": "MARKETPLACE",
  "amount": { "value": 250000, "currency": "VND" },
  "context": {
    "order_id": "...",
    "seller_id": "...",
    "items_count": 3,
    "device": "ios",
    "location": { "lat": 10.78, "lng": 106.69 }
  },
  "trace_id": "..."
}
```

> Mọi consumer phải tolerate **forward-compat** (thêm field mới không break) và **null-safe**.

---

## 8. Error code catalog (rút gọn)

| Code | HTTP | Khi nào |
|---|---|---|
| AUTH_INVALID_CREDENTIALS | 401 | Sai password |
| AUTH_TOKEN_EXPIRED | 401 | Access token hết hạn |
| AUTH_TOKEN_INVALID | 401 | JWT malformed/signature sai |
| AUTH_MFA_REQUIRED | 401 | Cần MFA challenge |
| AUTH_FORBIDDEN | 403 | Đúng token nhưng không quyền |
| KYC_LEVEL_INSUFFICIENT | 403 | Cần KYC cao hơn |
| WALLET_INSUFFICIENT_BALANCE | 422 | Không đủ tiền |
| WALLET_LIMIT_EXCEEDED | 422 | Vượt limit ngày/tháng |
| WALLET_PIN_INVALID | 401 | PIN sai |
| WALLET_PIN_LOCKED | 423 | Đã lock |
| WALLET_FROZEN | 423 | Ví bị đóng băng |
| PAYMENT_DECLINED | 422 | Card decline / 3DS fail |
| FRAUD_HOLD | 423 | Risk hold, kèm `step_up_required` |
| IDEMPOTENCY_KEY_REPLAY | 200 | Trả lại response cũ |
| IDEMPOTENCY_KEY_CONFLICT | 409 | Cùng key, body khác |
| INVENTORY_INSUFFICIENT | 422 | Hết hàng |
| VOUCHER_INVALID | 422 | Hết hạn / không đủ điều kiện |
| VOUCHER_QUOTA_EXCEEDED | 422 | Hết quota |
| ORDER_STATE_INVALID | 422 | Sai chuyển trạng thái |
| ADDRESS_OUT_OF_SERVICE_AREA | 422 | Ngoài vùng phục vụ |
| RIDE_NO_DRIVER_FOUND | 503 | Không tìm được driver |
| RATE_LIMIT_EXCEEDED | 429 | Rate limit |
| VALIDATION_FAILED | 400 | Body sai schema |
| RESOURCE_NOT_FOUND | 404 | Không tồn tại |
| INTERNAL_ERROR | 500 | Bug / DB down |

---

## 9. Bảo mật API (checklist)

- ✅ Mọi endpoint **mặc định auth required**. Public phải khai báo rõ.
- ✅ `Idempotency-Key` **bắt buộc** cho mọi POST tạo tiền/order.
- ✅ Rate limit per user per endpoint (tại API Gateway).
- ✅ Validate schema **trước** khi vào business logic.
- ✅ PIN ví: **không bao giờ** gửi qua query/log.
- ✅ Webhook PSP: verify signature HMAC + IP allowlist.
- ✅ Admin API: mTLS + IP allowlist + audit log mỗi action.
- ✅ Mobile gửi PAN: **không qua backend** — gửi trực tiếp PSP SDK.

---

## 10. Cross-reference API ↔ Entity ↔ BR/UC

| API endpoint | Entity chính | BR | UC |
|---|---|---|---|
| POST /v1/auth/register | users, sessions | BR-COR-01 | UC-X-01 |
| POST /v1/auth/login | users, sessions, devices | BR-COR-02 | UC-X-02 |
| POST /v1/kyc/submit | kyc_records | BR-COR-05 | UC-FT-02 |
| GET /v1/wallet/balance | accounts, balance_snapshots | BR-FT-01 | — |
| POST /v1/wallet/transfers | transactions, journal_entries | BR-FT-04 | UC-FT-05 ⭐ |
| POST /v1/wallet/pay/qr/confirm | transactions, journal_entries | BR-FT-05 | UC-FT-06 |
| POST /v1/wallet/topup/intents | payment_intents, topups | BR-FT-02, 03 | UC-FT-04 |
| POST /v1/orders | orders, inventory_reservations | BR-MP-04, 05, 06 | UC-MP-05 ⭐ |
| POST /v1/orders/{id}/return-requests | return_requests | BR-MP-07 | UC-MP-08 |
| POST /v1/delivery/food/orders | food_orders | BR-DL-01 | UC-DL-01 |
| POST /v1/delivery/ride/requests | ride_trips, dispatch_offers | BR-DL-02, 05 | UC-DL-02, UC-DL-22 ⭐ |
| WS /v1/ws/delivery/tracking | driver_locations, ride_trips | BR-DL-06 | UC-DL-05 |
| POST /v1/vouchers/validate | vouchers | BR-COR-08 | UC-X-04 |
| GET /v1/loyalty/balance | loyalty_accounts | BR-COR-07 | UC-X-03 |
| POST /v1/support/tickets | support_tickets | BR-COR-10 | UC-X-10 |

---

## 11. Anti-patterns API design

- 🚧 **Quên `Idempotency-Key`** cho POST tiền → user tap 2 lần = trừ 2 lần.
- 🚧 **Trả raw error stack** ra client → leak internal.
- 🚧 **Gộp 1 endpoint làm 10 thứ** (`POST /do`) → khó cache, khó audit, khó rate limit.
- 🚧 **Để client tự tính tổng tiền** → ta gửi `subtotal, discount, total` chính xác từ server.
- 🚧 **Field tên không nhất quán** (`user_id` chỗ này, `userId` chỗ kia) → chọn 1 style (snake_case khuyến nghị) và stick.
- 🚧 **Không version API** → khi đổi field break tất cả mobile cũ.
- 🚧 **Trả PII không cần thiết** (full CCCD, email) → minimize response.
- 🚧 **Endpoint admin trong cùng base với public** → tách `admin-api.superapp.vn`.

---

➡️ **Tiếp theo:** [`../learning/02-nghiep-vu-fintech.md`](../learning/02-nghiep-vu-fintech.md) — học sâu nghiệp vụ FinTech.
