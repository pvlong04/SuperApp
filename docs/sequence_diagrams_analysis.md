# 🔀 Phân Tích Chi Tiết — Sequence Diagrams (Sơ Đồ Tuần Tự)

> **Nguồn:** [sequence_diagrams.html](file:///d:/Super/SuperApp/docs/sequence_diagrams.html)  
> **Tổng số sơ đồ:** 10 System Interactions

---

## 1. Checkout & Thanh Toán Đơn Hàng

### Mô tả
Luồng tương tác giữa User, Cart, Catalog, Order, Promotion, Payment, Wallet, Notification và Merchant khi checkout.

### Participants
`User` → `Cart` → `Catalog` → `Promotion` → `Order` → `Payment` → `Wallet` → `Notification` → `Merchant`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | User | Cart | `getCartItems()` | Lấy danh sách giỏ hàng |
| 2 | Cart | Catalog | `validateSkuStock(skuIds)` | Kiểm tra tồn kho SKU |
| 3 | Catalog | Cart | `stockConfirmed` | Xác nhận còn hàng |
| 4 | Cart | User | `cartSummary` | Trả tóm tắt giỏ hàng |
| 5 | User | Order | `createOrder(items, address, idempotencyKey)` | Tạo đơn hàng |
| 6 | Order | Catalog | `lockStock(skuIds, qty)` | **Lock stock trước payment** |
| 7 | Order | Promo | `validateVoucher(code)` | Kiểm tra voucher |
| 8 | Order | Payment | `processPayment(amount, method)` | Xử lý thanh toán |
| 9a | **alt Wallet** | Wallet | `deductBalance(amount)` | Trừ ví |
| 9b | **alt Gateway** | Payment | `redirectToGateway()` → `webhookCallback()` | Redirect thanh toán bên thứ 3 |
| 10a | **Payment Success** | Order→Catalog | `confirmStockDeduct` → notify User+Merchant | Xác nhận + thông báo |
| 10b | **Payment Failed** | Order→Catalog | `releaseStockLock` → `orderCancelled` | Trả stock + hủy đơn |

### Cơ chế kỹ thuật
- **Stock Lock:** Lock stock TRƯỚC payment, release nếu payment fail
- **Idempotency:** `idempotencyKey` → retry an toàn, trả order cũ nếu key trùng
- **Snapshot:** `order_items` lưu `product_name` + `unit_price` tại thời điểm tạo

---

## 2. Giao Đồ Ăn End-to-End

### Mô tả
Luồng đầy đủ từ đặt đồ ăn → thanh toán → nhà hàng chuẩn bị → dispatch tài xế → giao hàng → tính earning.

### Participants
`User` → `Food` → `Payment` → `Restaurant` → `Driver` → `Notification` → `Wallet`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | User | Food | `createFoodOrder(restaurantId, items, options)` | Tạo đơn đồ ăn |
| 2 | Food | Payment | `processPayment(amount)` | Thanh toán |
| 3 | Food | Restaurant + Notif | `notifyNewOrder()` | Thông báo nhà hàng |
| 4 | Restaurant | Food | `acceptOrder()` → status=PREPARING | Nhà hàng nhận đơn |
| 5 | Restaurant | Food | `foodReady()` | Món đã sẵn sàng |
| 6 | Food | Driver | `createDriverJob(type=FOOD, refId)` | Tạo job cho tài xế |
| 7 | Driver | Driver | `matchNearestAvailable()` | Tìm tài xế gần nhất |
| 8 | Driver | Restaurant | `arrivedAtRestaurant()` → `handoverFood()` | Lấy đồ ăn |
| 9 | Driver | Food | `pickedUp()` → `markDelivered()` | Giao hàng |
| 10 | Food | Driver | `recordEarning(driverId, jobId)` | Ghi thu nhập |
| 11 | Driver | Wallet | `creditDriverBalance(driverId, amount)` | Cộng tiền vào ví driver |

### Cơ chế kỹ thuật
- **Earnings Flow:** Food → Driver (ghi `driver_earnings`) → Wallet (credit). Không gọi trực tiếp Food→Wallet
- **Group Order:** `host_user_id` tạo `join_code` để mọi người tham gia

---

## 3. Đặt Xe Ride-Hailing

### Mô tả
Đặt xe từ request → matching driver → GPS tracking realtime → thanh toán.

### Participants
`User` → `Ride` → `Driver` → `Payment` → `Wallet` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | User | Ride | `requestRide(pickup, destination, stops)` | Yêu cầu đặt xe |
| 2 | Ride | Ride | `calculateFare(distance, surgeMultiplier)` | Tính giá ước tính |
| 3 | User | Ride | `confirmBooking(idempotencyKey)` | Xác nhận đặt |
| 4 | Ride | Driver | `broadcastToNearbyDrivers(location, radius)` | Broadcast tìm tài xế |
| 5 | Driver | Ride | `driverAccepted(driverId)` → status=MATCHED | Tài xế chấp nhận |
| 6 | Driver | Ride | `arrivedAtPickup()` | Đến điểm đón |
| 7 | User | Ride | `startTrip()` → status=IN_PROGRESS | Bắt đầu chuyến |
| 8 | **loop 5s** | Ride | `updateLocation(lat, lng)` → save `ride_locations` | GPS tracking liên tục |
| 9 | Driver | Ride | `completeTrip()` → `calculateActualFare()` | Hoàn tất, tính giá thực |
| 10 | Ride | Payment | `chargeUser(actualFare)` | Thu tiền user |
| 11 | Ride | Wallet | `creditDriverEarning()` | Cộng tiền driver |
| 12 | User | Ride | `rateDriver(stars, comment)` | Đánh giá |

### Cơ chế kỹ thuật
- **Surge Pricing:** `rides.surge_multiplier` tăng giá dựa trên demand/supply
- **GPS Tracking:** `ride_locations` ghi lat/lng mỗi 5s
- **Multi-stop:** `ride_stops` với `stop_order`

---

## 4. Flash Sale — High Concurrency

### Mô tả
Xử lý flash sale với Redis atomic operations để chống oversell.

### Participants
`User` → `Promotion` → `Redis` → `Order` → `Payment` → `Catalog` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | User | Promo | `viewFlashSale(saleId)` | Xem flash sale |
| 2 | User | Promo | `attemptPurchase(skuId, qty)` | Thử mua |
| 3 | Promo | Redis | `DECRBY flash_stock:{skuId} qty` | Atomic giảm stock |
| 4a | **Stock Available** | Order | `createOrder(sku, salePrice)` → Payment (timeout=15min) | Tạo đơn + thanh toán |
| 4b | **Out of Stock** | Redis | `INCRBY` rollback → User: `soldOut` | Hết hàng, rollback |
| 5a | **Payment Success** | Catalog | `confirmStockDeduct(skuId)` | Trừ stock DB |
| 5b | **Payment Timeout** | Redis | `INCRBY` rollback → User: `orderCancelled` | Timeout, trả stock |

### Cơ chế kỹ thuật
- **Redis Atomic:** `DECRBY` đảm bảo atomic — throughput cao, không DB lock
- **Rollback:** Payment timeout 15 phút → `INCRBY` trả stock
- **Double Write:** Sau payment success, cập nhật cả MySQL (`skus.stock`)

---

## 5. Thanh Toán Gateway & Webhook

### Mô tả
Chi tiết tương tác với payment gateway (VNPay/MoMo/ZaloPay) qua webhook callback.

### Participants
`User` → `SuperApp` → `Payment` → `Gateway` → `Webhook` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | User | App | `selectPaymentMethod(VNPAY)` | Chọn phương thức |
| 2 | App | Payment | `createPayment(refType, refId, amount)` | Tạo payment record (PENDING) |
| 3 | Payment | Gateway | `initiateCharge(amount, returnUrl)` | Gửi request đến gateway |
| 4 | Gateway | Payment | `paymentUrl` → App redirect User | Redirect user đến trang thanh toán |
| 5 | User | Gateway | Complete payment on gateway | User thanh toán trên gateway |
| 6 | Gateway | Webhook | `POST /webhook/vnpay (txnId, status)` | Gateway callback |
| 7 | Webhook | Webhook | `save webhook_event(external_id, payload)` | Lưu event (idempotent) |
| 8 | Webhook | Payment | `updatePayment(txnId, SUCCESS)` | Cập nhật trạng thái |
| 9 | Payment | Notif | `sendPaymentConfirmation(userId)` | Thông báo thành công |

### Cơ chế kỹ thuật
- **Idempotency:** `webhook_events.external_id` (Unique Key) → xử lý webhook chỉ 1 lần
- **Retry:** `payment_retries` ghi mỗi lần retry với `attempt_number` + `error_code`
- **Polymorphic:** `payments.ref_type` (ORDER/RIDE/FOOD/WALLET) + `ref_id` → 1 bảng payment cho mọi module

---

## 6. Fraud Detection — AI Module

### Mô tả
Phát hiện gian lận tự động khi có giao dịch đáng ngờ, tích hợp với payment module.

### Participants
`Payment` → `AI/Fraud` → `Redis` → `Admin` → `Notification` → `User`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | Payment | AI | `analyzeTransaction(userId, amount, deviceFp)` | Gửi giao dịch để phân tích |
| 2 | AI | AI | `log fraud_feature_logs` | Ghi features cho ML model |
| 3 | AI | Redis | `get failedAttempts24h(userId)` | Lấy lịch sử thất bại 24h |
| 4 | AI | AI | `calculateRiskScore(amount, device, ip, history)` | Tính điểm rủi ro |
| 5a | **Low Risk** | Payment | `decision = ALLOW` | Cho phép giao dịch |
| 5b | **Medium Risk** | Payment→User | `decision = REVIEW_2FA` → yêu cầu TOTP | Yêu cầu xác thực thêm |
| 5c | **High Risk** | AI→Admin | `create fraud_alert(BLOCK)` + `moderation_item(ESCALATED)` | Chặn + báo admin |

### Cơ chế kỹ thuật
- **Feature Logs:** `fraud_feature_logs` ghi amount, device_fp_hash, ip_country, num_failed_24h
- **Decision:** ALLOW / REVIEW_2FA / BLOCK
- **Escalation:** BLOCK → tạo `moderation_item` trong admin queue

---

## 7. Wallet Transfer P2P qua QR Code

### Mô tả
Chuyển tiền P2P giữa 2 user qua QR code với 2FA gating cho giao dịch lớn.

### Participants
`Receiver` → `Sender` → `Wallet` → `2FA` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | Receiver | Wallet | `generateQR(amount)` | Tạo QR code |
| 2 | Wallet | Wallet | `create wallet_qr_token(TTL 5min)` | Token tạm thời 5 phút |
| 3 | Sender | Wallet | `scanQR(token)` | Scan mã QR |
| 4 | Wallet | Wallet | Validate token + check `expires_at` + check balance | Kiểm tra hợp lệ |
| 5 | **alt > daily_limit** | 2FA→Sender | Yêu cầu TOTP code → verify | 2FA cho giao dịch lớn |
| 6 | Wallet | Wallet | `TRANSFER_OUT (sender, -amount, @Version)` | Trừ tiền sender |
| 7 | Wallet | Wallet | `TRANSFER_IN (receiver, +amount, @Version)` | Cộng tiền receiver |
| 8 | Wallet | Wallet | Invalidate QR token | Vô hiệu hóa token |
| 9 | Wallet | Notif | Notify cả sender và receiver | Thông báo 2 bên |

### Cơ chế kỹ thuật
- **QR Token:** TTL 5 phút, invalidate sau khi dùng
- **2FA Gate:** Giao dịch vượt `wallet_limits.daily_limit` → bắt buộc TOTP
- **Double-Entry:** TRANSFER_OUT + TRANSFER_IN là 2 transactions đối xứng
- **Optimistic Lock:** `wallets.version` `@Version` chống concurrent race condition

---

## 8. Chat Realtime — WebSocket STOMP

### Mô tả
Tin nhắn realtime với typing indicator, read receipt, recall và file attachments.

### Participants
`UserA` → `UserB` → `WebSocket` → `Chat` → `MinIO` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | UserA | WS | `STOMP CONNECT (Bearer JWT)` | Kết nối WebSocket |
| 2 | WS | WS | Authenticate + subscribe `/ws/v1/chats/{convId}` | Xác thực + subscribe |
| 3 | UserA | Chat | `POST /chats/conversations/{id}/messages` | Gửi tin nhắn |
| 4 | Chat | WS→UserB | Broadcast message | UserB nhận tin realtime |
| 5 | UserB | Chat | `POST .../read (messageId)` → WS→UserA | Read receipt |
| 6 | UserA | WS→UserB | Typing indicator (WS frame) | Hiển thị "đang gõ..." |
| 7 | UserA | Chat→MinIO | `POST .../attachments` → upload → broadcast | Gửi file đính kèm |
| 8 | UserA | Chat | `DELETE /chats/messages/{id}` (recall 2min) | Thu hồi tin nhắn |
| 9 | **alt offline** | Notif | Push notification (FCM) | Fallback FCM nếu offline |

### Cơ chế kỹ thuật
- **STOMP Auth:** CONNECT frame header `Authorization: Bearer JWT`
- **Recall:** Tin nhắn có thể recall trong 2 phút, set `recalled=true`
- **Block:** `chat_blocks` kiểm tra trước khi gửi → 403 nếu blocked
- **Offline:** Fallback push notification qua FCM (`device_tokens`)

---

## 9. Driver Dispatch — Job Lifecycle

### Mô tả
Chi tiết luồng broadcast job, accept/reject với timeout 15s, và state transitions.

### Participants
`Ride/Food` → `DispatchService` → `Redis GEO` → `WebSocket` → `Driver1` → `Driver2` → `DriverJob` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | Ride | Dispatch | `requestDriver(type, location, refId)` | Yêu cầu tìm tài xế |
| 2 | Dispatch | Redis | `GEORADIUS(location, 5km)` | Tìm tài xế trong bán kính 5km |
| 3 | Dispatch | Dispatch | `filter(online, vehicleType, !busy)` | Lọc tài xế phù hợp |
| 4 | Dispatch | Job | `create driver_job(status=OFFERED)` | Tạo job offer |
| 5 | Dispatch | WS→Driver1 | Send to `/ws/v1/driver/jobs` (15s timeout) | Gửi offer cho Driver1 |
| 6a | **Driver1 Accepts** | Job | `POST /driver/jobs/{id}/accept` → status=ACCEPTED | Chấp nhận → assign |
| 6b | **Driver1 Rejects/Timeout** | WS→Driver2 | Broadcast next driver | Chuyển cho driver tiếp theo |
| 7 | Driver | Job | `arrived` → `picked-up` → `delivered` | State transitions |
| 8 | Job | Job | `record driver_earnings` | Ghi thu nhập |

### Cơ chế kỹ thuật
- **Redis GEO:** GEORADIUS tìm gần nhất; Online=GEOADD, Offline=GEOREM
- **15s Timeout:** Auto broadcast driver tiếp theo nếu không phản hồi
- **Job Types:** RIDE / FOOD / PARCEL — polymorphic `ref_id`

---

## 10. Review & Moderation

### Mô tả
Luồng đánh giá sản phẩm, report vi phạm, và admin moderation.

### Participants
`User` → `Reporter` → `Review` → `Order` → `Shop` → `Admin` → `Notification`

### Luồng tương tác

| # | Từ | Đến | Message | Mô tả |
|---|-----|------|---------|-------|
| 1 | User | Review | `POST /products/{id}/reviews (stars, text)` | Đăng đánh giá |
| 2 | Review | Order | Verify user has DELIVERED order with this SKU | Kiểm tra quyền review |
| 3 | Review | Review | Save review (status=PUBLISHED) | Lưu review |
| 4 | Shop | Review | `POST /reviews/{id}/reply` | Merchant phản hồi |
| 5 | Reporter | Review | `POST /reviews/{id}/report (reason)` | Báo cáo vi phạm |
| 6 | Review | Admin | `create moderation_item(type=REVIEW)` | Đưa vào queue admin |
| 7 | Admin | Review | `POST /admin/reviews/{id}/moderate` | Admin xử lý |
| 7a | **Approve** | | status=APPROVED | Chấp nhận |
| 7b | **Hide** | Notif | status=HIDDEN + notify author | Ẩn + thông báo |
| 7c | **Delete** | Notif | Soft delete + notify author | Xóa mềm + thông báo |
| 8 | User | Review | `POST /reviews/{id}/helpful (vote)` | Vote hữu ích |

### Cơ chế kỹ thuật
- **Prerequisite:** Chỉ user có đơn DELIVERED chứa SKU đó mới được review
- **Moderation:** Report → `moderation_item` → Admin resolve: approve/hide/delete
- **Delete Window:** User chỉ xóa review của mình trong 24h đầu
- **Shop Reply:** MERCHANT+OWN có thể reply review của shop mình

---

## 🔍 Review & Đánh Giá — Sequence Diagrams

### ✅ Điểm tốt

1. **Tương tác module rõ ràng:** Mỗi sơ đồ chỉ rõ message giữa các module, dễ implement
2. **Alt/Loop đúng chuẩn:** Sử dụng đúng cú pháp `alt`, `else`, `loop` của Mermaid
3. **Polymorphic design nhất quán:** `payments.ref_type`, `driver_jobs.type` thể hiện xuyên suốt
4. **Notes bổ sung tốt:** Mỗi sơ đồ có note giải thích kỹ thuật chi tiết

### ⚠️ Vấn đề phát hiện

| # | Sơ đồ | Vấn đề | Mức độ | Chi tiết |
|---|-------|--------|--------|----------|
| 1 | **#1 Checkout** | Thiếu Fraud Check | 🔴 Quan trọng | Activity diagram #1 có Fraud Check trước checkout, nhưng sequence diagram không thể hiện bước `ai.FraudClient.score()` |
| 2 | **#2 Food** | Food gọi trực tiếp Restaurant | 🟡 Trung bình | Sơ đồ dùng `Restaurant` participant nhưng thực tế nên là `Merchant` module, vì restaurant thuộc food module |
| 3 | **#3 Ride** | `Ride` gọi trực tiếp `Wallet` | 🟡 Trung bình | Line `Ride->>Wallet: creditDriverEarning()` — nhưng theo sequence #2 (Food), flow đúng là Ride → Driver (ghi earnings) → Wallet. Cần nhất quán |
| 4 | **#3 Ride** | Thiếu nhánh driver reject | 🟡 Trung bình | Không có `alt` khi driver từ chối, chỉ có happy path (so sánh với sơ đồ #9 có đầy đủ) |
| 5 | **#5 Gateway** | Webhook participant tách riêng | 🟢 Nhỏ | `Webhook` là participant riêng nhưng thực tế là endpoint trong Payment module, không phải service riêng |
| 6 | **#6 Fraud** | Payment gọi AI ở đầu | 🟡 Trung bình | Sơ đồ cho thấy Payment gọi AI, nhưng activity diagram #1 cho thấy Fraud Check xảy ra ở bước Checkout Preview (trước khi tạo payment) — cần xác nhận thời điểm gọi |
| 7 | **#7 Wallet P2P** | `wallet_2fa` vs `user_2fa` | 🟢 Nhỏ | Note ghi "wallet_2fa TOTP" nhưng activity diagram #6 dùng `user_2fa` — cần xác nhận 2FA cho wallet là entity riêng hay dùng chung |
| 8 | **#9 Dispatch** | Driver1 tiếp tục sau reject | 🔴 Bug logic | Lines 517-522: Sau khi Driver1 reject (line 510), các bước arrived/picked-up/delivered vẫn dùng `Driver1` thay vì `Driver2` hoặc generic "AssignedDriver" |
| 9 | **#10 Review** | Thiếu update aggregate rating | 🟢 Nhỏ | Sau khi tạo review, cần cập nhật `avg_rating` + `review_count` trên product/shop nhưng sơ đồ không thể hiện |

### 🏗️ Đề xuất cải thiện

1. **Thêm Fraud Check vào Checkout sequence:** Thêm bước `Order->>AI: fraudCheck()` trước `processPayment`
2. **Nhất quán Earnings flow:** Chuẩn hóa: Service → Driver (ghi earnings) → Wallet (credit), áp dụng cho cả Ride và Food
3. **Fix Driver dispatch bug:** Sơ đồ #9: sau reject path, dùng `Driver2` cho các bước tiếp theo thay vì `Driver1`
4. **Thêm error handling:** Bổ sung `alt` cho timeout, network error, service unavailable
5. **Đồng bộ Fraud trigger point:** Xác nhận rõ Fraud Check xảy ra ở Checkout Preview (trước Order) hay ở Payment (sau Order)
