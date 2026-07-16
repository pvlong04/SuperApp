# 🔄 Phân Tích Chi Tiết — Activity Diagrams (Sơ Đồ Hoạt Động)

> **Nguồn:** [activity_diagrams.html](file:///d:/Super/SuperApp/docs/activity_diagrams.html)
> **Tổng số sơ đồ:** 11 Business Flows

---

## 1. Luồng Mua Hàng E-Commerce

### Mô tả
Toàn bộ quy trình mua sắm từ duyệt sản phẩm đến hoàn tất đơn hàng, bao gồm cơ chế chống gian lận (Fraud Check), áp dụng voucher và hỗ trợ đa phương thức thanh toán.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 🔍 Chọn sản phẩm | User duyệt catalog và chọn sản phẩm muốn mua |
| 2 | 🛒 Thêm vào giỏ hàng | Sản phẩm được thêm vào cart module |
| 3 | 📋 Checkout Preview | Hệ thống tạo bản xem trước đơn hàng |
| 4 | 🛡️ Fraud Check | AI Fraud Client đánh giá rủi ro giao dịch → 3 kết quả: ALLOW / REVIEW / BLOCK |
| 5a | ❌ BLOCK | Từ chối giao dịch, cảnh báo Admin |
| 5b | 🔐 REVIEW → 2FA | Yêu cầu xác thực 2 yếu tố trước khi tiếp tục |
| 5c | ✅ ALLOW | Cho phép tiếp tục checkout |
| 6 | 🎫 Áp dụng Voucher? | Nhánh quyết định: có/không áp dụng mã giảm giá |
| 7 | Validate Voucher | Promotion module kiểm tra tính hợp lệ voucher |
| 8 | 💳 Chọn phương thức | 3 nhánh: **Wallet** (trừ số dư) / **VNPay-MoMo** (redirect gateway) / **COD** |
| 9 | ✅ Tạo đơn hàng | Đơn hàng được tạo trong Order module |
| 10 | 📢 Thông báo Merchant | Notification gửi đến merchant |
| 11 | Merchant xác nhận → Đóng gói → SHIPPING → DELIVERED | Luồng fulfillment |
| 12 | ✅ User xác nhận COMPLETED | User xác nhận đã nhận hàng |
| 13 | ⭐ Đánh giá | User đánh giá sản phẩm |

### Modules tham gia
`catalog` → `cart` → `ai.FraudClient` → `promotion` → `order` → `payment` → `wallet` → `notification` → `merchant` → `review`

### Cơ chế kỹ thuật
- **Fraud Check:** `/checkout/preview` gọi `ai.FraudClient.score()` — Decision: ALLOW / REVIEW_2FA / BLOCK
- **Idempotency:** `orders.idempotency_key` chống tạo đơn trùng khi retry
- **Status flow:** PENDING → CONFIRMED → PACKED → SHIPPING → DELIVERED → COMPLETED

---

## 2. Luồng Đặt Đồ Ăn

### Mô tả
Quy trình đặt đồ ăn hỗ trợ đặt nhóm (group order), từ chọn nhà hàng đến giao hàng thành công.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 🍜 Duyệt nhà hàng | User tìm kiếm và chọn nhà hàng |
| 2 | 📖 Xem menu | Hiển thị danh sách món ăn |
| 3 | 🍕 Chọn món + Tùy chọn | User chọn món kèm options (Size/Topping) |
| 4 | 👥 Đặt nhóm? | Nhánh: đặt cá nhân hoặc tạo group order |
| 5a | Tạo group order + share join_code | Host tạo nhóm, chia sẻ mã tham gia |
| 5b | Thành viên chọn món | Các thành viên tham gia chọn món riêng |
| 6 | Xác nhận đơn | Finalize đơn hàng |
| 7 | 💳 Thanh toán | Xử lý payment |
| 8 | 🏪 Nhà hàng nhận đơn → 👨‍🍳 Chuẩn bị | Restaurant chuẩn bị món |
| 9 | 📡 Dispatch tài xế | Hệ thống tìm và gán tài xế |
| 10 | 🏍️ Tài xế đến → 📦 Lấy đồ → 🚀 Đang giao | Driver pickup & deliver |
| 11 | ✅ Giao thành công → ⭐ Đánh giá | Hoàn tất và review |

### Modules tham gia
`food` → `payment` → `driver` → `notification` → `review`

### Cơ chế kỹ thuật
- **Group Order:** `group_food_orders` — nhiều người chọn món chung qua `join_code`
- **Menu Options:** `menu_options` → `menu_option_values` cho tùy chọn Size/Topping

---

## 3. Luồng Đặt Xe (Ride-Hailing)

### Mô tả
Booking xe hỗ trợ multi-stop, surge pricing giờ cao điểm, GPS tracking realtime.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 📍 Chọn điểm đón & đích | User nhập pickup và destination |
| 2 | 🛑 Thêm điểm dừng? | Tuỳ chọn thêm ride_stops (multi-stop) |
| 3 | 💰 Ước tính giá | Tính phí dựa trên khoảng cách |
| 4 | 📈 Surge giờ cao điểm? | Áp dụng surge_multiplier nếu nhu cầu cao |
| 5 | Xác nhận đặt xe | User confirm booking |
| 6 | 📡 Broadcast đến tài xế gần | Hệ thống tìm driver online gần nhất |
| 7 | 🏍️ Tài xế chấp nhận → 🚗 Đến đón | Driver nhận job và di chuyển đến pickup |
| 8 | 📍 GPS tracking realtime | Ghi nhận vị trí liên tục |
| 9 | 🏁 Đến nơi → 💳 Thanh toán → ⭐ Đánh giá | Hoàn tất trip |

### Modules tham gia
`ride` → `driver` → `payment` → `wallet` → `notification`

### Cơ chế kỹ thuật
- **Tracking:** `ride_locations` ghi GPS mỗi vài giây; `driver_location_history` lưu lịch sử
- **Dispatch:** `driver_jobs` type=RIDE, status: OFFERED → ACCEPTED → ARRIVED → PICKED_UP → DELIVERED

---

## 4. Luồng Ví Điện Tử & Thanh Toán

### Mô tả
Ba chức năng chính: nạp tiền (Top-up), thanh toán (Payment), và chuyển khoản P2P qua QR code.

### Các bước chi tiết

| Nhánh | Bước | Mô tả |
|-------|------|-------|
| **Nạp tiền** | Chọn số tiền → Payment Gateway → Webhook xác nhận | Cộng balance + tạo `wallet_transaction` loại TOPUP |
| **Thanh toán** | Kiểm tra balance → Đủ tiền? (Có: trừ balance / Không: redirect nạp tiền) | Trừ balance + tạo `wallet_transaction` loại PAYMENT |
| **Chuyển khoản** | Scan QR / Nhập ID → Xác minh người nhận → Tạo 2 transaction đối xứng | TRANSFER_OUT + TRANSFER_IN |
| **Kết thúc** | Cập nhật `balance_after` | Tất cả nhánh hội tụ về update balance |

### Modules tham gia
`wallet` → `payment` → `notification`

### Cơ chế kỹ thuật
- **Optimistic Lock:** `wallets.version` (`@Version`) — an toàn concurrent update
- **QR Transfer:** `wallet_qr_tokens` tạo token tạm thời với `amount` + `expires_at`
- **Giới hạn:** `wallet_limits` phân theo KYC tier (BASIC / VERIFIED / PREMIUM)

---

## 5. Luồng Flash Sale

### Mô tả
Mua hàng flash sale sử dụng Redis atomic operations để xử lý hàng ngàn request đồng thời.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 🔥 Flash Sale bắt đầu | Sự kiện flash sale active |
| 2 | User xem `flash_sale_items` | Danh sách sản phẩm sale |
| 3 | Nhấn Mua Ngay | User click purchase |
| 4 | 📡 Redis: DECR stock | Atomic decrement stock trong Redis |
| 5 | Stock > 0? | Kiểm tra còn hàng hay không |
| 5a | ✅ Lock slot thành công | Giữ chỗ cho user |
| 5b | ❌ Hết hàng | Trả về soldOut |
| 6 | Tạo đơn hàng → 💳 Thanh toán 15 phút | Timeout payment 15 phút |
| 7a | ✅ Thanh toán OK → Xác nhận đơn | Hoàn tất |
| 7b | ❌ Thanh toán fail → Rollback Redis stock → Hủy đơn | Trả stock về Redis |

### Modules tham gia
`promotion` → `catalog` → `order` → `payment` → `notification`

### Cơ chế kỹ thuật
- **Redis:** Stock cache bằng Redis, `DECR` atomic tránh DB bottleneck
- **Rollback:** Payment fail → INCR stock lại Redis + cập nhật DB

---

## 6. Luồng Đăng Ký & Xác Thực

### Mô tả
Đăng ký tài khoản đa phương thức (Email/Phone + OTP hoặc Google OAuth), quản lý 2FA.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 👤 Người dùng mới | User bắt đầu đăng ký |
| 2 | 📱 Phương thức? | Email/Phone hoặc Google OAuth |
| 3a | Email/Phone → Nhập thông tin → Gửi OTP → Nhập OTP → Verify | Xác thực qua mã OTP |
| 3b | Google OAuth → Redirect → Callback → Tạo/Liên kết `oauth_accounts` | Đăng nhập OAuth |
| 4 | Tạo User + UserProfile | Tạo bản ghi trong identity module |
| 5 | Cấp `refresh_token` + JWT | Session module tạo token |
| 6 | Tạo `user_session` | Ghi nhận phiên đăng nhập |
| 7 | 🔐 Bật 2FA? | Tuỳ chọn tạo TOTP secret (`user_2fa`) |
| 8 | ✅ Đăng nhập thành công | Hoàn tất |

### Modules tham gia
`identity` → `session` → `user`

### Cơ chế kỹ thuật
- **Register (identity):** `POST /auth/register` — tạo user mới
- **Login (session):** `POST /auth/login` hoặc `/auth/login/otp` — Session owns login flow
- **RBAC:** Gán roles USER/MERCHANT/DRIVER/ADMIN với permissions cụ thể
- **Login Attempt:** `login_attempts` ghi mọi lần đăng nhập để phát hiện brute force

---

## 7. Luồng Returns & Disputes (Đổi Trả / Khiếu Nại)

### Mô tả
Quy trình xử lý khiếu nại và đổi trả sau khi đơn hàng được giao.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 📦 Đơn hàng DELIVERED/COMPLETED | Điều kiện tiên quyết |
| 2 | ❓ Vấn đề? | 2 nhánh: Khiếu nại hoặc Trả hàng |
| **Nhánh Khiếu nại** | | |
| 3a | Tạo `order_dispute` | Ghi nhận khiếu nại |
| 4a | 💬 Dispute thread messages | Buyer-Seller trao đổi |
| 5a | 🤝 Tự giải quyết? | Nếu có → RESOLVED; Nếu không → Escalate Admin |
| 6a | ⚖️ Admin phân xử | Favor User (Refund) hoặc Favor Shop (giữ nguyên) |
| **Nhánh Trả hàng** | | |
| 3b | Tạo `order_return` → Chọn `order_return_items` | Chọn mặt hàng trả lại |
| 4b | Gửi hàng trả lại → Merchant kiểm tra | Merchant xác nhận tình trạng hàng |
| 5b | Chấp nhận → Refund / Từ chối → Escalate Admin | Kết quả kiểm tra |
| **Kết thúc** | 📢 Thông báo các bên | Notification gửi đến tất cả bên liên quan |

### Modules tham gia
`returns` → `order` → `payment` → `admin` → `notification`

### Cơ chế kỹ thuật
- **Dispute:** `order_disputes` + `order_dispute_messages` tạo thread trao đổi
- **Admin Resolve:** `POST /admin/disputes/{id}/resolve` với `favor=USER` hoặc `SHOP`

---

## 8. Luồng KYC Verification

### Mô tả
Xác minh danh tính điện tử — quyết định hạn mức ví và quyền đăng ký merchant/driver.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 📄 Submit CCCD/Passport + Selfie | User upload giấy tờ |
| 2 | `kyc_documents` status = PENDING | Tạo bản ghi chờ duyệt |
| 3 | 📋 Admin KYC Queue | Admin nhận request vào hàng đợi |
| 4 | ⚖️ Admin Review | Admin kiểm tra tài liệu |
| 4a | ✅ APPROVED → Cập nhật `kyc_tier` | Nâng cấp tier |
| 4b | ❌ REJECTED + lý do → Thông báo User submit lại | Yêu cầu bổ sung |
| 5 | 🔓 Mở khóa quyền lợi | Wallet limits nâng hạn mức, cho phép đăng ký Merchant/Driver |

### Modules tham gia
`user` → `admin` → `wallet` → `notification`

### Cơ chế kỹ thuật
- **Gate-keeping:** Merchant/Driver register yêu cầu KYC APPROVED
- **Tier:** `wallet_limits` phân theo `kyc_tier`: BASIC (chưa KYC) / VERIFIED / PREMIUM

---

## 9. Luồng Merchant Onboarding

### Mô tả
Đăng ký làm merchant, tạo shop, cấu hình và bắt đầu bán hàng.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 👤 User KYC APPROVED | Điều kiện tiên quyết |
| 2 | `POST /merchant/register` | Đăng ký merchant |
| 3 | Tạo `merchants` record | Ghi nhận merchant |
| 4 | Tạo shop trên catalog | Tạo cửa hàng |
| 5 | Cấu hình `shipping_methods` | Thiết lập phương thức vận chuyển |
| 6 | 📦 Đăng sản phẩm đầu tiên | Upload products |
| 7 | Admin verify shop? | Có: VERIFIED badge / Chưa: hoạt động không badge |
| 8 | 🛒 Bắt đầu nhận đơn | Shop live |
| 9 | 📊 Dashboard KPI → 💰 merchant_payouts | Xem thống kê, rút tiền |

### Modules tham gia
`merchant` → `identity` → `catalog` → `admin` → `wallet`

### Cơ chế kỹ thuật
- **Prerequisite:** KYC phải APPROVED trước khi đăng ký merchant
- **Payout:** `POST /merchant/payouts/withdraw` — rút tiền về tài khoản ngân hàng

---

## 10. Luồng AI Chatbot (RAG Pipeline)

### Mô tả
Tư vấn khách hàng bằng AI chatbot sử dụng RAG (Retrieval-Augmented Generation) pipeline.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 👤 User mở chatbot | Bắt đầu phiên chat |
| 2 | `POST /ai/chatbot/sessions` → Tạo `ai_session` | Tạo session mới |
| 3 | 💬 Gửi tin nhắn | User đặt câu hỏi |
| 4 | Embed câu hỏi → vector | Chuyển text thành embedding vector |
| 5 | 🔍 Qdrant: tìm FAQ tương tự | Vector search tìm documents liên quan |
| 6 | Xây dựng context (RAG) | Ghép context từ retrieved documents |
| 7 | 🤖 LLM Generate | Non-stream (response đầy đủ) hoặc Stream SSE (từng token) |
| 8 | Lưu `ai_message` | Persist vào DB |
| 9 | 👍👎 User feedback? | Tuỳ chọn lưu `ai_feedback` |
| 10 | Tiếp tục chat (loop về bước 3) | Vòng lặp hội thoại |

### Modules tham gia
`ai` → `search (Qdrant)` → `catalog (product data)`

### Cơ chế kỹ thuật
- **RAG:** Admin ingest FAQ (`POST /ai/chatbot/ingest`) → chunk + embed vào Qdrant
- **Streaming:** SSE endpoint trả first token < 800ms. Circuit breaker bảo vệ LLM budget

---

## 11. Luồng Driver Registration & Dispatch

### Mô tả
Đăng ký tài xế, toggle online/offline, nhận job và xử lý dispatch lifecycle.

### Các bước chi tiết

| Bước | Hành động | Mô tả |
|------|-----------|-------|
| 1 | 👤 User KYC APPROVED | Điều kiện tiên quyết |
| 2 | `POST /driver/register` | Đăng ký tài xế |
| 3 | Tạo driver + thêm vehicles | Ghi nhận thông tin xe |
| 4 | 🟢 Toggle Online | Driver bật trạng thái online |
| 5 | GEOADD Redis — vị trí sẵn sàng | Lưu vị trí vào Redis GEO |
| 6 | 📡 Nhận Job Offer qua WebSocket | Hệ thống gửi job offer |
| 7 | ⏱️ Phản hồi trong 15s? | Accept → ACCEPTED / Reject-Timeout → broadcast driver khác |
| 8 | 🏍️ Di chuyển đến pickup → ARRIVED → PICKED_UP | Driver đến lấy hàng/khách |
| 9 | 🚀 GPS tracking → DELIVERED | Di chuyển và giao hàng |
| 10 | 💰 Ghi `driver_earnings` | Ghi nhận thu nhập |
| 11 | 📊 Cập nhật `incentive_progress` | Theo dõi tiến độ incentive |

### Modules tham gia
`driver` → `identity` → `ride/food/parcel` → `wallet` → `notification`

### Cơ chế kỹ thuật
- **Job Types:** `driver_jobs.type` = RIDE / FOOD / PARCEL — polymorphic `ref_id`
- **Status Flow:** OFFERED → ACCEPTED → ARRIVED → PICKED_UP → DELIVERED
- **Earnings:** `driver_earnings` ghi BASE + TIP + INCENTIVE cho mỗi job hoàn tất

---

## 🔍 Review & Đánh Giá — Activity Diagrams

### ✅ Điểm tốt

1. **Phủ đầy đủ nghiệp vụ:** 11 flows bao quát hầu hết business domains chính
2. **Fraud Check tích hợp tốt:** Luồng E-Commerce có fraud check 3 cấp (ALLOW/REVIEW/BLOCK)
3. **Kỹ thuật cụ thể:** Ghi rõ Redis DECR, Optimistic Locking, Idempotency Key
4. **Status flow rõ ràng:** Mỗi entity có lifecycle status được ghi rõ
5. **Multi-path:** Các nhánh quyết định (decision nodes) thể hiện đủ các trường hợp

### ⚠️ Vấn đề phát hiện

| # | Sơ đồ | Vấn đề | Mức độ | Chi tiết |
|---|-------|--------|--------|----------|
| 1 | **#1 E-Commerce** | Thiếu bước lock stock | 🔴 Quan trọng | Sơ đồ checkout không có bước lock stock trước payment (nhưng sequence diagram #1 có). Cần thêm bước `lockStock` trước thanh toán để nhất quán |
| 2 | **#1 E-Commerce** | Thiếu xử lý payment failed | 🟡 Trung bình | Không có nhánh khi Wallet không đủ tiền hoặc Gateway callback thất bại |
| 3 | **#2 Food** | Thiếu module `cart` | 🟢 Nhỏ | Food flow không qua cart module — cần xác nhận food có cart riêng hay order trực tiếp |
| 4 | **#3 Ride** | Thiếu nhánh "không tìm được tài xế" | 🟡 Trung bình | Không xử lý trường hợp broadcast nhưng không ai nhận job |
| 5 | **#4 Wallet** | Thiếu 2FA cho chuyển khoản lớn | 🟡 Trung bình | Sequence diagram #7 có 2FA gating cho amount > daily_limit, nhưng activity diagram không thể hiện |
| 6 | **#5 Flash Sale** | Thiếu bước sync DB sau payment success | 🟢 Nhỏ | Note có ghi "stock cũng được cập nhật trong MySQL" nhưng sơ đồ không có bước này |
| 7 | **#6 Auth** | Sơ đồ gộp Register + Login | 🟡 Trung bình | Register và Login là 2 flows khác nhau nhưng bị gộp chung, có thể gây nhầm lẫn |
| 8 | **#7 Returns** | HTML nằm ngoài container `.ct` | 🔴 Bug HTML | Sơ đồ #7–#11 nằm ngoài thẻ `</div>` đóng `.ct` ở line 340, có thể ảnh hưởng layout |
| 9 | **#9 Merchant** | Thiếu bước gán ROLE MERCHANT | 🟡 Trung bình | Sau register, user cần được gán role MERCHANT trong identity module, sơ đồ không thể hiện |
| 10 | **#10 AI Chatbot** | Thiếu error handling cho LLM timeout | 🟢 Nhỏ | Không có nhánh khi LLM không phản hồi (note có đề cập circuit breaker nhưng sơ đồ không có) |
| 11 | **#11 Driver** | Inconsistency actor sau reject | 🟢 Nhỏ | Sau reject/timeout → broadcast Driver2, nhưng các bước tiếp theo vẫn dùng chung flow |

### 🏗️ Đề xuất cải thiện

1. **Thêm error paths:** Mỗi sơ đồ nên có ít nhất 1 nhánh xử lý lỗi (payment failed, timeout, not found)
2. **Tách Register vs Login:** Sơ đồ #6 nên tách thành 2 sơ đồ riêng biệt
3. **Fix HTML structure:** Sửa thẻ `</div>` đóng `.ct` ở line 340 — di chuyển xuống sau sơ đồ #11
4. **Đồng bộ với Sequence Diagrams:** Đảm bảo activity và sequence diagrams phản ánh cùng logic (ví dụ: stock lock, 2FA)
5. **Thêm swimlanes:** Cân nhắc dùng subgraph để phân biệt rõ module nào xử lý bước nào
