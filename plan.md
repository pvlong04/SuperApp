# SuperApp API List v2.2.1 — Full enumeration 20 module

> Source: `plan-v2-2-1-final.md`. Enumerate đầy đủ endpoint của 20 module bounded-context + cross-cutting (webhook, geo, actuator, WebSocket).
>
> Tổng **270 HTTP + 5 WS = 275 endpoint** (cao hơn ước lượng "~190" trong plan v2.1, do enumerate đầy đủ tất cả CRUD + admin variants). Cộng từ 259 module endpoint + 4 webhook + 4 geo + 3 actuator = 270 HTTP.

---

## Conventions

- **Base path**: `/api/v1` (trừ `/ws/v1/*` cho WebSocket và `/actuator/*` cho Spring Actuator).
- **Auth column**:
  | Value | Ý nghĩa |
  |---|---|
  | `PUBLIC` | Không cần token |
  | `USER` | JWT user thường (bất kỳ role) |
  | `USER+OWN` | JWT + `@PreAuthorize` chỉ owner resource |
  | `MERCHANT` | Role MERCHANT |
  | `MERCHANT+OWN` | Role MERCHANT + owner shop/product |
  | `DRIVER` | Role DRIVER |
  | `DRIVER+OWN` | Role DRIVER + owner job |
  | `ADMIN` | Role ADMIN |
  | `WEBHOOK` | HMAC SHA512 + IP allowlist (không JWT) |
- **Rate limit**: default 100/min/IP anon, 500/min/user auth. Sensitive endpoint (login, OTP send) 5/min/IP. Driver location 30/min.
- **Idempotency**: POST tạo resource (orders, rides, payments, transfers) yêu cầu header `Idempotency-Key: <uuid>` TTL 24h.
- **Pagination**: offset `?page=0&size=20&sort=createdAt,desc` HOẶC cursor `?cursor=<opaque>&limit=20`. 1 endpoint = 1 kiểu.
- **Response envelope**: `{ success, code, message, data, timestamp, traceId }`.
- **WebSocket auth**: STOMP CONNECT frame header `Authorization: Bearer <jwt>`.

---

## Summary

| # | Module | HTTP endpoints |
|---|---|---|
| 1 | identity | 11 |
| 2 | session | 9 |
| 3 | user | 15 |
| 4 | catalog | 26 |
| 5 | cart | 9 |
| 6 | order | 15 |
| 7 | returns | 10 |
| 8 | merchant | 12 |
| 9 | driver | 17 |
| 10 | ride | 13 |
| 11 | food | 16 |
| 12 | payment | 11 |
| 13 | wallet | 13 |
| 14 | promotion | 14 |
| 15 | review | 9 |
| 16 | chat | 10 |
| 17 | notification | 8 |
| 18 | search | 9 |
| 19 | ai | 13 |
| 20 | admin | 19 |
| A | Webhooks | 4 |
| B | Geo | 4 |
| C | Actuator | 3 |
| D | WebSocket | 5 |
| | **Total** | **275** (270 HTTP + 5 WS) |

---

## 1. `identity` (11)

> Note: 3 endpoint `/admin/users/{id}/roles*` và `/admin/permissions` (#9–11) sống ở module identity (không phải admin) vì owner logic là RBAC engine; admin chỉ là caller. Path prefix `/admin/*` chỉ phản ánh quyền truy cập, không phản ánh module ownership.

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /auth/register | PUBLIC | Đăng ký user mới (email + phone + password) |
| 2 | GET | /users/me | USER | Identity info của user hiện tại (id, email, roles) |
| 3 | PUT | /users/me/password | USER | Đổi password (cần old password) |
| 4 | POST | /auth/2fa/setup | USER | Khởi tạo TOTP secret, trả QR code |
| 5 | POST | /auth/2fa/verify | USER | Xác nhận TOTP code → enable 2FA |
| 6 | DELETE | /auth/2fa | USER | Tắt 2FA (cần TOTP code hiện tại) |
| 7 | GET | /auth/oauth/google/start | PUBLIC | Redirect Google OAuth consent |
| 8 | GET | /auth/oauth/google/callback | PUBLIC | Callback Google → trả JWT + refresh |
| 9 | POST | /admin/users/{id}/roles | ADMIN | Gán role cho user |
| 10 | DELETE | /admin/users/{id}/roles/{roleName} | ADMIN | Bỏ role của user |
| 11 | GET | /admin/permissions | ADMIN | List permission catalog (RBAC) |

## 2. `session` (9)

> Note: Password-reset (consume OTP `purpose=reset-password`), email-verify, phone-verify consume endpoint **deferred Phase 2** — MVP chỉ có OTP send (#9), chưa có endpoint consume cho 3 luồng đó. PUT email/phone change cũng deferred.

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /auth/login | PUBLIC | Login password (email/phone + password) — moved từ identity v2.2.1 vì session owns login flow |
| 2 | POST | /auth/login/otp/start | PUBLIC | Login OTP bước 1 — gửi OTP về phone |
| 3 | POST | /auth/login/otp/verify | PUBLIC | Login OTP bước 2 — verify code → JWT |
| 4 | POST | /auth/refresh-token | PUBLIC | Refresh JWT (rotate access + refresh, revoke cũ) |
| 5 | POST | /auth/logout | USER | Logout session hiện tại (revoke refresh) |
| 6 | GET | /users/me/sessions | USER | List active session (device, IP, lastSeen) |
| 7 | DELETE | /users/me/sessions/{id} | USER+OWN | Revoke 1 session cụ thể |
| 8 | DELETE | /users/me/sessions | USER | Revoke tất cả session (logout all devices) |
| 9 | POST | /auth/otp/send | PUBLIC | Gửi OTP generic (purpose: register/reset-password/verify-email) |

## 3. `user` (15)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /users/me/profile | USER | Profile chi tiết (name, dob, gender, language) |
| 2 | PUT | /users/me/profile | USER | Update profile |
| 3 | POST | /users/me/avatar | USER | Upload avatar (multipart → MinIO) |
| 4 | GET | /users/me/addresses | USER | List địa chỉ của user |
| 5 | POST | /users/me/addresses | USER | Thêm địa chỉ mới |
| 6 | PUT | /users/me/addresses/{id} | USER+OWN | Update địa chỉ |
| 7 | DELETE | /users/me/addresses/{id} | USER+OWN | Xoá địa chỉ |
| 8 | PUT | /users/me/addresses/{id}/default | USER+OWN | Set địa chỉ default |
| 9 | POST | /users/me/kyc | USER | Submit hồ sơ KYC (upload CCCD/passport + selfie) |
| 10 | GET | /users/me/kyc | USER | Trạng thái KYC + lịch sử duyệt |
| 11 | GET | /users/me/privacy | USER | Lấy privacy settings |
| 12 | PUT | /users/me/privacy | USER | Update privacy settings (show profile, last-seen...) |
| 13 | POST | /users/me/device-tokens | USER | Register FCM token (push notification) |
| 14 | DELETE | /users/me/device-tokens/{token} | USER | Unregister FCM token |
| 15 | DELETE | /users/me | USER | Delete-me soft (cron hard sau 30d) |

## 4. `catalog` (26)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /categories | PUBLIC | Category tree |
| 2 | GET | /categories/{id} | PUBLIC | Detail category + breadcrumb |
| 3 | GET | /products | PUBLIC | List/search/filter sản phẩm (FTS, category, price, sort) |
| 4 | GET | /products/{id} | PUBLIC | Chi tiết sản phẩm + SKU + ảnh + attribute |
| 5 | GET | /products/{id}/questions | PUBLIC | List Q&A sản phẩm |
| 6 | POST | /products/{id}/questions | USER | Đặt câu hỏi sản phẩm |
| 7 | GET | /shops/{id} | PUBLIC | Shop detail public |
| 8 | GET | /shops/{id}/products | PUBLIC | List sản phẩm của shop |
| 9 | POST | /shops/{id}/follow | USER | Follow shop |
| 10 | DELETE | /shops/{id}/follow | USER | Unfollow shop |
| 11 | POST | /products/{id}/favorites | USER | Thêm sản phẩm vào yêu thích |
| 12 | DELETE | /products/{id}/favorites | USER | Bỏ yêu thích |
| 13 | GET | /users/me/favorites | USER | List sản phẩm yêu thích của tôi |
| 14 | POST | /merchant/products | MERCHANT | Tạo sản phẩm mới |
| 15 | PUT | /merchant/products/{id} | MERCHANT+OWN | Update sản phẩm |
| 16 | DELETE | /merchant/products/{id} | MERCHANT+OWN | Xoá sản phẩm (soft) |
| 17 | POST | /merchant/products/{id}/skus | MERCHANT+OWN | Thêm SKU (variant) |
| 18 | PUT | /merchant/products/{id}/skus/{skuId} | MERCHANT+OWN | Update SKU (price, stock @Version optimistic) |
| 19 | DELETE | /merchant/products/{id}/skus/{skuId} | MERCHANT+OWN | Xoá SKU |
| 20 | POST | /merchant/products/{id}/images | MERCHANT+OWN | Upload ảnh sản phẩm (multi-file, MinIO) |
| 21 | DELETE | /merchant/products/{id}/images/{imgId} | MERCHANT+OWN | Xoá ảnh |
| 22 | POST | /merchant/products/{id}/questions/{qId}/answer | MERCHANT+OWN | Trả lời Q&A |
| 23 | POST | /admin/categories | ADMIN | Tạo category |
| 24 | PUT | /admin/categories/{id} | ADMIN | Update category |
| 25 | DELETE | /admin/categories/{id} | ADMIN | Xoá category (soft) |
| 26 | POST | /admin/shops/{id}/verify | ADMIN | Verify shop (badge) |

## 5. `cart` (9)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /cart | USER | Lấy cart hiện tại (write-through Redis + MySQL) |
| 2 | POST | /cart/items | USER | Thêm SKU vào cart (qty) |
| 3 | PUT | /cart/items/{itemId} | USER+OWN | Update qty 1 item |
| 4 | DELETE | /cart/items/{itemId} | USER+OWN | Xoá 1 item |
| 5 | DELETE | /cart | USER | Clear toàn bộ cart |
| 6 | POST | /cart/items/{itemId}/save | USER+OWN | Move item → saved-for-later |
| 7 | POST | /cart/saved-items/{itemId}/restore | USER+OWN | Restore saved → cart |
| 8 | GET | /cart/saved-items | USER | List saved-for-later |
| 9 | POST | /cart/voucher/preview | USER | Preview discount cho cart hiện tại — server đọc cartId của user → tính total → gọi `promotion.VoucherService.preview()`. Body chỉ cần `{code}`. Khác `POST /vouchers/preview` (stateless, body `{code, items[]}`). |

## 6. `order` (15)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /checkout/preview | USER | Preview tổng đơn (giá, ship, voucher, fraud risk) |
| 2 | POST | /checkout/place-order | USER | Đặt đơn (Idempotency-Key, fraud check, stock lock) |
| 3 | GET | /orders | USER | List đơn của user |
| 4 | GET | /orders/{id} | USER+OWN | Chi tiết đơn |
| 5 | POST | /orders/{id}/cancel | USER+OWN | Cancel (PENDING/CONFIRMED/PACKED/SHIPPING) |
| 6 | POST | /orders/{id}/confirm-received | USER+OWN | DELIVERED → COMPLETED, release tiền shop |
| 7 | GET | /orders/{id}/history | USER+OWN | Lịch sử state change |
| 8 | GET | /orders/{id}/items | USER+OWN | List items snapshot |
| 9 | GET | /orders/{id}/shipments | USER+OWN | Tracking shipment |
| 10 | POST | /orders/{id}/tip | USER+OWN | Tip cho shipper (sau giao) |
| 11 | GET | /orders/{id}/invoice | USER+OWN | URL signed download invoice PDF |
| 12 | GET | /merchant/orders | MERCHANT | List đơn của shop |
| 13 | POST | /merchant/orders/{id}/pack | MERCHANT+OWN | CONFIRMED → PACKED |
| 14 | POST | /merchant/orders/{id}/ship | MERCHANT+OWN | PACKED → SHIPPING |
| 15 | POST | /merchant/orders/{id}/deliver | MERCHANT+OWN | SHIPPING → DELIVERED |

## 7. `returns` (10)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /orders/{id}/disputes | USER+OWN | Tạo dispute cho đơn |
| 2 | GET | /disputes | USER | List dispute của user |
| 3 | GET | /merchant/disputes | MERCHANT | List dispute liên quan shop |
| 4 | GET | /disputes/{id} | USER+OWN/MERCHANT+OWN | Chi tiết dispute |
| 5 | GET | /disputes/{id}/messages | USER+OWN/MERCHANT+OWN | List tin nhắn dispute thread |
| 6 | POST | /disputes/{id}/messages | USER+OWN/MERCHANT+OWN | Gửi tin nhắn dispute |
| 7 | POST | /orders/{id}/returns | USER+OWN | Tạo yêu cầu trả hàng (chỉ DELIVERED/COMPLETED) |
| 8 | GET | /returns | USER | List return của tôi |
| 9 | GET | /returns/{id} | USER+OWN | Chi tiết return + items |
| 10 | POST | /admin/disputes/{id}/resolve | ADMIN | Resolve dispute (favor user/shop, refund amount) |

## 8. `merchant` (12)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /merchant/register | USER | Đăng ký làm merchant (cần KYC approved) |
| 2 | GET | /merchant/me | MERCHANT | Profile merchant |
| 3 | PUT | /merchant/me | MERCHANT | Update profile merchant |
| 4 | GET | /merchant/dashboard | MERCHANT | KPI (sales, orders, ratings, GMV) |
| 5 | GET | /merchant/payouts | MERCHANT | List payout đã/đang xử lý |
| 6 | POST | /merchant/payouts/withdraw | MERCHANT | Request rút payout về bank |
| 7 | GET | /merchant/shipping-methods | MERCHANT | List shipping method shop |
| 8 | POST | /merchant/shipping-methods | MERCHANT | Tạo shipping method |
| 9 | PUT | /merchant/shipping-methods/{id} | MERCHANT+OWN | Update |
| 10 | DELETE | /merchant/shipping-methods/{id} | MERCHANT+OWN | Xoá |
| 11 | POST | /merchant/bulk-import/products | MERCHANT | Upload CSV import sản phẩm |
| 12 | GET | /merchant/bulk-import/jobs/{id} | MERCHANT+OWN | Trạng thái job import (progress, errors) |

## 9. `driver` (17)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /driver/register | USER | Đăng ký làm driver (cần KYC approved) |
| 2 | GET | /driver/me | DRIVER | Profile driver |
| 3 | PUT | /driver/me | DRIVER | Update profile driver |
| 4 | POST | /driver/me/vehicles | DRIVER | Thêm xe |
| 5 | PUT | /driver/me/vehicles/{id} | DRIVER+OWN | Update xe |
| 6 | DELETE | /driver/me/vehicles/{id} | DRIVER+OWN | Xoá xe |
| 7 | POST | /driver/me/online | DRIVER | Toggle online (GEOADD Redis) |
| 8 | POST | /driver/me/offline | DRIVER | Toggle offline (GEOREM Redis) |
| 9 | POST | /driver/location | DRIVER | Update vị trí REST fallback (rate 30/min) |
| 10 | GET | /driver/me/jobs/current | DRIVER | Job hiện tại (RIDE/FOOD/PARCEL theo type) |
| 11 | POST | /driver/jobs/{jobId}/accept | DRIVER+OWN | Accept job offer (trong 15s) |
| 12 | POST | /driver/jobs/{jobId}/reject | DRIVER+OWN | Reject job offer |
| 13 | POST | /driver/jobs/{jobId}/arrived | DRIVER+OWN | Đã tới pickup point |
| 14 | POST | /driver/jobs/{jobId}/picked-up | DRIVER+OWN | Đã pick-up khách/hàng |
| 15 | POST | /driver/jobs/{jobId}/delivered | DRIVER+OWN | Đã giao (complete job) |
| 16 | GET | /driver/me/earnings | DRIVER | List thu nhập (lọc theo ngày) |
| 17 | GET | /driver/me/incentives | DRIVER | List incentive + progress |

## 10. `ride` (13)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /rides/estimate | USER | Estimate giá + ETA (distance, surge) |
| 2 | POST | /rides | USER | Book ride (Idempotency-Key) → trigger driver.DispatchService |
| 3 | GET | /rides | USER | List ride của user |
| 4 | GET | /rides/{id} | USER+OWN | Detail ride |
| 5 | POST | /rides/{id}/cancel | USER+OWN | Huỷ ride |
| 6 | POST | /rides/{id}/rating | USER+OWN | Rate driver sau ride |
| 7 | POST | /rides/{id}/tip | USER+OWN | Tip driver |
| 8 | POST | /rides/{id}/sos | USER+OWN | SOS button → admin alert + notify |
| 9 | POST | /rides/estimate/multi-stop | USER | Estimate ride nhiều điểm |
| 10 | POST | /parcels | USER | Tạo parcel delivery (gọi driver.DispatchService PARCEL) |
| 11 | GET | /parcels | USER | List parcel |
| 12 | GET | /parcels/{id} | USER+OWN | Detail parcel + status |
| 13 | POST | /parcels/{id}/cancel | USER+OWN | Huỷ parcel |

## 11. `food` (16)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /restaurants | PUBLIC | List restaurant (FTS, cuisine, location) |
| 2 | GET | /restaurants/{id} | PUBLIC | Detail nhà hàng |
| 3 | POST | /restaurants/{id}/follow | USER | Follow nhà hàng |
| 4 | DELETE | /restaurants/{id}/follow | USER | Unfollow |
| 5 | GET | /users/me/restaurant-favorites | USER | List restaurant yêu thích |
| 6 | GET | /cuisines | PUBLIC | List loại ẩm thực |
| 7 | GET | /restaurants/{id}/menus | PUBLIC | Menu của nhà hàng |
| 8 | GET | /menu-items/{id} | PUBLIC | Detail menu item + options |
| 9 | POST | /food-orders | USER | Đặt food order (Idempotency-Key) → driver.DispatchService FOOD |
| 10 | GET | /food-orders | USER | List food order |
| 11 | GET | /food-orders/{id} | USER+OWN | Detail |
| 12 | POST | /food-orders/{id}/cancel | USER+OWN | Huỷ food order |
| 13 | POST | /group-orders | USER | Tạo group order (trả joinCode) |
| 14 | POST | /group-orders/{joinCode}/join | USER | Join group order qua joinCode |
| 15 | POST | /group-orders/{id}/place | USER+OWN | Host place group order |
| 16 | GET | /food-promotions | PUBLIC | List food promotion active |

## 12. `payment` (11)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /payment-methods | USER | List payment method đã lưu |
| 2 | POST | /payment-methods | USER | Save card token (qua gateway tokenize) |
| 3 | DELETE | /payment-methods/{id} | USER+OWN | Xoá payment method |
| 4 | POST | /payments/charge | USER | Initiate charge → paymentUrl gateway (VNPay/Momo/ZaloPay/COD/WALLET) |
| 5 | GET | /payments/{id}/status | USER+OWN | Trạng thái payment |
| 6 | POST | /payments/{id}/refund | USER+OWN | Request refund |
| 7 | GET | /refunds | USER | List refund của user |
| 8 | GET | /admin/refunds | ADMIN | Queue refund admin |
| 9 | GET | /admin/refunds/{id} | ADMIN | Detail refund |
| 10 | POST | /admin/refunds/{id}/approve | ADMIN | Duyệt refund (push tiền về user) |
| 11 | POST | /admin/refunds/{id}/reject | ADMIN | Từ chối refund (kèm lý do) |

## 13. `wallet` (13)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /wallet/balance | USER | Balance hiện tại + currency |
| 2 | GET | /wallet/transactions | USER | History giao dịch (paged) |
| 3 | POST | /wallet/topup | USER | Topup qua payment gateway |
| 4 | POST | /wallet/withdraw | USER | Withdraw về bank (cần 2FA nếu > limit) |
| 5 | POST | /wallet/transfer | USER | Transfer wallet → wallet (Idempotency-Key, 2FA > limit) |
| 6 | POST | /wallet/qr/generate | USER | Tạo QR receive (token TTL 5') |
| 7 | POST | /wallet/qr/pay | USER | Pay bằng QR scan (2FA > limit) |
| 8 | GET | /wallet/limits | USER | KYC tier limits hiện tại |
| 9 | POST | /wallet/2fa/totp/enable | USER | Enable TOTP riêng cho wallet (encrypted AES) |
| 10 | POST | /wallet/2fa/totp/verify | USER | Verify TOTP cho 1 operation |
| 11 | POST | /wallet/bank-accounts | USER | Add bank account (chờ micro-deposit) |
| 12 | POST | /wallet/bank-accounts/verify | USER | Verify micro-deposit amount |
| 13 | GET | /wallet/bank-accounts | USER | List bank accounts đã verify |

## 14. `promotion` (14)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /vouchers/{code} | PUBLIC | Detail voucher (FE banner) |
| 2 | POST | /vouchers/{code}/claim | USER | Claim voucher (full logic ở S29) |
| 3 | GET | /users/me/vouchers | USER | List voucher đã claim |
| 4 | POST | /vouchers/preview | USER | Preview discount stateless — body `{code, items[]}`, BE chỉ validate voucher + tính discount, KHÔNG đọc cart. S9 stub: SELECT voucher + tính discount theo PERCENT/FIXED + maxDiscount cap. |
| 5 | GET | /flash-sales | PUBLIC | List flash sale active |
| 6 | GET | /flash-sales/{id} | PUBLIC | Detail flash sale + items + stock Redis |
| 7 | GET | /users/me/loyalty | USER | Balance loyalty points |
| 8 | GET | /users/me/loyalty/history | USER | History points (earn/redeem) |
| 9 | GET | /loyalty/rewards | PUBLIC | Reward catalog |
| 10 | POST | /loyalty/rewards/{id}/redeem | USER | Redeem reward (trừ points) |
| 11 | GET | /banners | PUBLIC | List banner active (theo placement) |
| 12 | POST | /admin/promotions | ADMIN | Tạo promotion (system voucher, flash sale) |
| 13 | PUT | /admin/promotions/{id} | ADMIN | Update promotion |
| 14 | DELETE | /admin/promotions/{id} | ADMIN | Xoá promotion (soft) |

## 15. `review` (9)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /products/{id}/reviews | USER+OWN | Create review (chỉ sau DELIVERED đơn chứa SKU) |
| 2 | GET | /products/{id}/reviews | PUBLIC | List review sản phẩm (paged + filter star) |
| 3 | GET | /shops/{id}/reviews | PUBLIC | List review aggregated theo shop |
| 4 | GET | /users/me/reviews | USER | Review tôi đã viết |
| 5 | POST | /reviews/{id}/helpful | USER | Vote helpful |
| 6 | POST | /reviews/{id}/report | USER | Report review (spam/abuse) |
| 7 | POST | /reviews/{id}/reply | MERCHANT+OWN | Shop reply review |
| 8 | DELETE | /reviews/{id} | USER+OWN | Xoá review của mình (window 24h) |
| 9 | POST | /admin/reviews/{id}/moderate | ADMIN | Moderate (approve / hide / delete) |

## 16. `chat` (10)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /chats/conversations | USER | List conversation của user |
| 2 | POST | /chats/conversations | USER | Create conversation 1-1 (target userId) |
| 3 | GET | /chats/conversations/{id} | USER+OWN | Detail conversation |
| 4 | GET | /chats/conversations/{id}/messages | USER+OWN | List messages (cursor pagination) |
| 5 | POST | /chats/conversations/{id}/messages | USER+OWN | Send message (text) |
| 6 | POST | /chats/conversations/{id}/attachments | USER+OWN | Upload attachment (MinIO) |
| 7 | POST | /chats/conversations/{id}/read | USER+OWN | Mark read up to messageId |
| 8 | POST | /chats/users/{userId}/block | USER | Block user |
| 9 | DELETE | /chats/users/{userId}/block | USER | Unblock |
| 10 | DELETE | /chats/messages/{id} | USER+OWN | Recall message (window 2') |

## 17. `notification` (8)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /notifications | USER | List notification (paged) |
| 2 | POST | /notifications/{id}/read | USER+OWN | Mark read 1 notification |
| 3 | POST | /notifications/read-all | USER | Mark read all |
| 4 | GET | /notifications/unread-count | USER | Badge count |
| 5 | GET | /users/me/notification-preferences | USER | Lấy settings noti theo channel |
| 6 | PUT | /users/me/notification-preferences | USER | Update settings |
| 7 | GET | /users/me/notification-dnd | USER | DND schedule (giờ không nhận push) |
| 8 | PUT | /users/me/notification-dnd | USER | Update DND schedule |

## 18. `search` (9)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /search/products | PUBLIC | FTS products (ngram parser) |
| 2 | GET | /search/restaurants | PUBLIC | FTS restaurants |
| 3 | GET | /search/food-items | PUBLIC | FTS menu items |
| 4 | GET | /search/suggest | PUBLIC | Autocomplete keyword (Redis zset) |
| 5 | GET | /search/trending | PUBLIC | Trending keywords (24h zset rotate) |
| 6 | GET | /users/me/search-history | USER | History keyword user đã search |
| 7 | DELETE | /users/me/search-history | USER | Clear history |
| 8 | POST | /search/image | USER | Upload ảnh → CLIP encode → Qdrant top-20 (S33) |
| 9 | GET | /search/image/health | PUBLIC | Health check CLIP AI service |

## 19. `ai` (13)

> Note: Fraud và image-search KHÔNG expose endpoint riêng. Fraud được gọi nội bộ qua `ai.FraudClient.score()` từ `/checkout/preview` (xem plan-v2-2-1-final.md section 11.3). Image-search public endpoint là `POST /search/image` (search #8) — `ai` module chỉ là Java→Python bridge.

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /ai/chatbot/sessions | USER | Start session chatbot |
| 2 | POST | /ai/chatbot/sessions/{id}/messages | USER+OWN | Send message → reply (non-stream) |
| 3 | POST | /ai/chatbot/sessions/{id}/messages/stream | USER+OWN | SSE streaming reply (first token < 800ms) |
| 4 | GET | /ai/chatbot/sessions/{id}/history | USER+OWN | History messages của session |
| 5 | POST | /ai/chatbot/messages/{msgId}/feedback | USER+OWN | Thumbs up/down phản hồi |
| 6 | POST | /ai/chatbot/ingest | ADMIN | Ingest FAQ document → chunk + embed Qdrant |
| 7 | GET | /ai/recommendations/home | USER | Recommend home (L1+L3 blend, response có `coldStart`) |
| 8 | GET | /ai/recommendations/similar/{productId} | PUBLIC | Sản phẩm tương tự (Qdrant content) |
| 9 | GET | /ai/recommendations/fbt | USER | Frequently bought together (theo cart hiện tại) |
| 10 | POST | /ai/recommendations/feedback | USER | Click feedback (rerank session) |
| 11 | GET | /ai-demo/als/recommend | PUBLIC | Demo ALS Amazon dataset (trang riêng, KHÔNG phục vụ SuperApp catalog) |
| 12 | POST | /admin/ai-demo/als/train | ADMIN | Trigger train ALS lại (cron mặc định) |
| 13 | GET | /admin/ai/budget/usage | ADMIN | Token usage hôm nay + circuit breaker status |

## 20. `admin` (19)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /admin/dashboard | ADMIN | KPI tổng (GMV, DAU, orders 24h, ride count, food count) |
| 2 | GET | /admin/users | ADMIN | List user (cursor + filter status/kyc/role) — qua admin/query layer |
| 3 | GET | /admin/users/{id} | ADMIN | Detail user (kèm last_order_date, total_spent) |
| 4 | POST | /admin/users/{id}/ban | ADMIN | Ban user (kèm reason, duration) |
| 5 | POST | /admin/users/{id}/unban | ADMIN | Unban |
| 6 | GET | /admin/moderation/queue | ADMIN | Queue moderation (review, message, shop, product) |
| 7 | POST | /admin/moderation/{id}/resolve | ADMIN | Resolve item (approve/hide/escalate) |
| 8 | GET | /admin/disputes | ADMIN | Queue dispute (mirror của returns admin) |
| 9 | GET | /admin/settings | ADMIN | Get system settings (cache 5') |
| 10 | PUT | /admin/settings | ADMIN | Update settings + invalidate cache |
| 11 | GET | /admin/audit-logs | ADMIN | List audit logs (filter tier: critical/normal/file) |
| 12 | GET | /admin/banners | ADMIN | List banner CRUD |
| 13 | POST | /admin/banners | ADMIN | Create banner |
| 14 | PUT | /admin/banners/{id} | ADMIN | Update banner |
| 15 | DELETE | /admin/banners/{id} | ADMIN | Delete banner |
| 16 | GET | /admin/shops | ADMIN | List shop (filter verification status) |
| 17 | GET | /admin/kyc | ADMIN | KYC queue (filter PENDING/APPROVED/REJECTED) |
| 18 | POST | /admin/kyc/{id}/approve | ADMIN | Approve KYC |
| 19 | POST | /admin/kyc/{id}/reject | ADMIN | Reject KYC (kèm lý do) |

---

## A. Webhooks (4)

> Tất cả: HMAC SHA512 verify (timing-safe `MessageDigest.isEqual`) + IP allowlist + INSERT `webhook_events` UNIQUE `externalId` dedupe → return 200 NGAY, listener `AFTER_COMMIT + @Async`.

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | POST | /api/webhooks/payments/vnpay | WEBHOOK | VNPay callback (S12) |
| 2 | POST | /api/webhooks/payments/momo | WEBHOOK | Momo callback (S27) |
| 3 | POST | /api/webhooks/payments/zalopay | WEBHOOK | ZaloPay callback (S27) |
| 4 | POST | /api/webhooks/sms/delivery | WEBHOOK | SMS delivery callback (mock console log) |

## B. Geo (4) — bridge Goong Maps

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /geo/forward | USER | Address string → coordinate (lat, lng) |
| 2 | GET | /geo/reverse | USER | Coordinate → address |
| 3 | GET | /geo/route | USER | Tính route giữa 2 điểm (distance + duration + polyline) |
| 4 | GET | /geo/autocomplete | USER | Autocomplete address (cache 24h Redis) |

## C. Actuator (3)

| # | Method | Path | Auth | Mô tả |
|---|---|---|---|---|
| 1 | GET | /actuator/health | PUBLIC | Health BE + downstream (MySQL, Redis, Qdrant, MinIO) |
| 2 | GET | /actuator/info | PUBLIC | App info (version, build commit) |
| 3 | GET | /actuator/prometheus | ADMIN | Prometheus scrape endpoint (Sprint 36+) |

## D. WebSocket (5)

> STOMP. CONNECT frame header `Authorization: Bearer <jwt>`. Subprotocol `bearer.<token>` fallback dev only.

| # | Path | Auth | Mô tả |
|---|---|---|---|
| 1 | /ws/v1/chats/{conversationId} | USER+OWN | Chat realtime (typing, read receipt, recall broadcast) |
| 2 | /ws/v1/rides/{rideId} | USER+OWN / DRIVER+OWN | Ride tracking (driver location 5s batch) |
| 3 | /ws/v1/food-orders/{orderId} | USER+OWN / DRIVER+OWN | Food order tracking |
| 4 | /ws/v1/driver/jobs | DRIVER | Driver inbox nhận job offer (`/queue/jobs`) |
| 5 | /ws/v1/notifications | USER | In-app notification realtime inbox |

---

## Cross-check vs plan v2.2.1 section 9 changes

| Item | Trong file này? |
|---|---|
| `/auth/login/otp/start` + `/auth/login/otp/verify` (không phải `/auth/login/otp` đơn) | ✓ session #1, #2 |
| `POST /admin/users/{id}/roles` + `DELETE /admin/users/{id}/roles/{roleName}` | ✓ identity #9, #10 |
| `GET /admin/refunds/{id}` detail | ✓ payment #9 |
| `GET /users/me/privacy` + PUT riêng (không gộp) | ✓ user #11, #12 |
| `/driver/jobs/{jobId}/{accept|reject|arrived|picked-up|delivered}` unified | ✓ driver #11–15 |
| Rate limit `/driver/location` = 30/min | ✓ driver #9 (note ở conventions) |
| `GET /ai/budget/usage` (admin) | ✓ ai #13 |
| `GET /search/image/health` | ✓ search #9 |
| `GET /ai-demo/als/recommend` (trang demo riêng) | ✓ ai #11 |
| `/ai/recommendations/home` blend L1+L3, có `coldStart` | ✓ ai #7 (note mô tả) |
| `/auth/login` về session (không identity) | ✓ session #1 (v2.2.1) |
| Fraud không expose endpoint, gọi nội bộ từ `/checkout/preview` | ✓ note ở section 19 |
| Image search public endpoint = `/search/image` (search #8), không phải `/ai/image-search` | ✓ note ở section 19 |
| Bỏ "3DS" trong `/payments/charge` | ✓ payment #4 không mention 3DS |

## Mapping endpoint → sprint (tóm tắt, dựa section 12 plan v2.2.1)

| Sprint | Module endpoints land |
|---|---|
| S1 | actuator |
| S2 | identity #1, #2 (register + /users/me skeleton) |
| S3 | session full (login, OTP, refresh, sessions) |
| S4 | user full |
| S5 | identity #9–11 (RBAC) + identity #3–8 (password, 2FA, OAuth) |
| S6–S7 | catalog full |
| S8 | cart #1–8 |
| S9 | promotion #4 (preview stub) + cart #9 (voucher preview, gọi promotion stub) |
| S10–S11 | order full |
| S12 | payment #1–7 + webhook vnpay |
| S13 | returns full |
| S14 | review full |
| S15 | chat #1–10 (REST + attachments + block + recall) |
| S16 | ws #1 (chat realtime: typing, read receipt, recall broadcast) |
| S17 | notification full + ws #5 |
| S18–S20 | ai #1–6 (chatbot) |
| S21 | driver #1–9 + geo #1–4 |
| S22 | driver #10–17 + ws #4 (HIGH RISK 1.5x — DriverJob + DispatchService) |
| S23–S24 | ride full + ws #2 |
| S25–S26 | food full + ws #3 |
| S27 | merchant full + payment #8–11 + webhook momo/zalopay |
| S28 | wallet #1–8 + wallet #11–13 (bank-accounts micro-deposit) |
| S29 | wallet #9–10 (2FA TOTP) + promotion #1–3, #5–14 (HIGH RISK 1.5x) |
| S30 | ai #7–10 (recommend L1+L3) |
| S31 | ai #11–12 (ALS demo + admin train) |
| S32 | fraud (internal, no public endpoint — gắn vào /checkout/preview) |
| S33 | search #8–9 (image search + health), CLIP integration |
| S34 | admin full |
| S35 | search #1–7 |
| S36 | actuator #3 + Grafana |

---

## Notes

- **Deferred Phase 2 (chưa có)**:
  - PUT/PATCH `users/me/email` (đổi email — yêu cầu OTP).
  - PUT/PATCH `users/me/phone` (đổi phone — yêu cầu OTP).
  - `POST /auth/password/reset` (consume OTP `purpose=reset-password` để reset password khi quên — hiện chỉ có `/auth/otp/send`).
  - `POST /auth/email/verify` (consume OTP `purpose=verify-email`).
  - `POST /auth/phone/verify` (consume OTP `purpose=verify-phone`).
- **Action endpoint** dùng dạng `POST /orders/{id}/cancel` (verb action), không dùng `DELETE` để phân biệt với xoá hẳn.
- **Owner check**: `USER+OWN` enforce qua `CustomPermissionEvaluator` đọc từ `module/identity/` (Redis cache 5'). Logic: resource có `ownerId == currentUserId` hoặc role ADMIN bypass.
- **Idempotency**: chỉ áp dụng POST sinh side-effect (order, ride, parcel, food-order, payment charge, wallet transfer/withdraw/topup, voucher claim). GET/PUT/DELETE không cần.
- **Total `~190`** trong plan v2.1 là ước lượng sớm; v2.2.1 enumerate đầy đủ ra **270 HTTP + 5 WS = 275 endpoint** (sau khi loại duplicate `/ai/fraud/checkout-preview` và `/ai/image-search`, move `/auth/login` về session). Plan-v2-2-1-final.md section 9 và S36 đã cập nhật theo.
- **Login module ownership**: `/auth/login` thuộc `session` (không identity) vì session owns "Login, OTP, refresh token" per plan-v2-2-1-final.md section 3. RBAC admin endpoints `/admin/users/{id}/roles*` ngoại lệ ở module identity (xem note đầu section 1).
