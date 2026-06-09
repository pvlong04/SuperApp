# SuperApp — Phân Tích Chi Tiết Các Field ERD (106 Entities · 20 Modules)

> Tài liệu phân tích từ `erd_details.html`. Mỗi field được giải thích rõ kiểu dữ liệu, ràng buộc và mục đích.

**Ký hiệu:** PK = Primary Key · FK = Foreign Key · UK = Unique Key

---

## 1. module-identity (7 entities)

> Quản lý xác thực, phân quyền RBAC. `users` là entity trung tâm toàn hệ thống.

### 1.1 `users`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID định danh duy nhất |
| `email` | varchar | UK | Email đăng nhập, unique toàn hệ thống |
| `phone` | varchar | UK | Số điện thoại, unique, dùng cho OTP |
| `password_hash` | varchar | | Mật khẩu đã hash (BCrypt/Argon2) |
| `status` | varchar | | Trạng thái: ACTIVE, INACTIVE, BANNED, PENDING |

### 1.2 `roles`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID vai trò |
| `name` | varchar | UK | Tên vai trò: ADMIN, USER, DRIVER, MERCHANT |

### 1.3 `permissions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID quyền |
| `code` | varchar | UK | Mã quyền dạng `MODULE:ACTION` (vd: `ORDER:CREATE`) |

### 1.4 `role_permissions` (bảng liên kết N-N)
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `role_id` | bigint | FK → roles | Vai trò được gán quyền |
| `permission_id` | bigint | FK → permissions | Quyền được gán cho vai trò |

### 1.5 `user_roles` (bảng liên kết N-N)
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `user_id` | bigint | FK → users | Người dùng |
| `role_id` | bigint | FK → roles | Vai trò được gán |

### 1.6 `user_2fa`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID bản ghi 2FA |
| `user_id` | bigint | FK → users | User sở hữu cấu hình 2FA |
| `totp_secret` | varchar | | Secret key cho TOTP (Google Authenticator) |
| `enabled` | boolean | | Bật/tắt xác thực 2 bước |

### 1.7 `oauth_accounts`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User liên kết |
| `provider` | varchar | | Nhà cung cấp OAuth: GOOGLE, FACEBOOK, APPLE |
| `provider_user_id` | varchar | | ID user phía provider |

---

## 2. module-session (4 entities)

> Quản lý phiên đăng nhập, refresh token, OTP và lịch sử đăng nhập.

### 2.1 `refresh_tokens`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User sở hữu token |
| `token_hash` | varchar | UK | Hash của refresh token, đảm bảo không trùng |
| `expires_at` | timestamp | | Thời điểm hết hạn token |
| `revoked` | boolean | | Đã bị thu hồi chưa (logout/đổi mật khẩu) |

### 2.2 `user_sessions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID phiên |
| `user_id` | bigint | FK → users | User |
| `device_info` | varchar | | Thông tin thiết bị (user-agent, model) |
| `ip_address` | varchar | | Địa chỉ IP khi đăng nhập |

### 2.3 `otp_records`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `phone` | varchar | | Số điện thoại nhận OTP |
| `purpose` | varchar | | Mục đích: LOGIN, REGISTER, RESET_PASSWORD |
| `code_hash` | varchar | | Hash của mã OTP |
| `expires_at` | timestamp | | Thời điểm OTP hết hạn |

### 2.4 `login_attempts`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User thực hiện đăng nhập |
| `ip_address` | varchar | | IP đăng nhập (dùng để rate-limit) |
| `success` | boolean | | Đăng nhập thành công hay thất bại |

---

## 3. module-user (5 entities)

> Hồ sơ người dùng, địa chỉ, KYC, cài đặt riêng tư và device token.

### 3.1 `user_profiles`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Liên kết đến bảng users (identity) |
| `full_name` | varchar | | Họ tên đầy đủ |
| `dob` | date | | Ngày sinh |
| `avatar_url` | varchar | | URL ảnh đại diện (lưu trên S3/CDN) |

### 3.2 `addresses`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User sở hữu |
| `label` | varchar | | Nhãn: "Nhà", "Công ty", "Khác" |
| `address_line` | varchar | | Địa chỉ chi tiết |
| `is_default` | boolean | | Có phải địa chỉ mặc định không |

### 3.3 `kyc_documents`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User nộp KYC |
| `doc_type` | varchar | | Loại giấy tờ: CMND, CCCD, PASSPORT |
| `status` | varchar | | Trạng thái: PENDING, APPROVED, REJECTED |

### 3.4 `privacy_settings`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User |
| `show_profile` | boolean | | Cho phép hiển thị hồ sơ công khai |

### 3.5 `device_tokens`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User sở hữu thiết bị |
| `fcm_token` | varchar | UK | Token Firebase Cloud Messaging, unique |
| `platform` | varchar | | Nền tảng: ANDROID, IOS, WEB |

---

## 4. module-catalog (10 entities)

> Sản phẩm, SKU, shop, danh mục. SKU dùng optimistic lock (`@Version`) cho stock.

### 4.1 `categories`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `parent_id` | bigint | FK → categories | Danh mục cha (self-ref, hỗ trợ cây phân cấp) |
| `name` | varchar | | Tên danh mục |
| `slug` | varchar | UK | URL-friendly slug, unique |

### 4.2 `shops`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `owner_user_id` | bigint | FK → users | User sở hữu shop |
| `name` | varchar | | Tên cửa hàng |
| `verified` | boolean | | Đã được xác minh bởi admin |

### 4.3 `products`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `shop_id` | bigint | FK → shops | Shop sở hữu sản phẩm |
| `category_id` | bigint | FK → categories | Danh mục sản phẩm |
| `name` | varchar | | Tên sản phẩm |
| `status` | varchar | | Trạng thái: ACTIVE, INACTIVE, DRAFT |

### 4.4 `skus`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `product_id` | bigint | FK → products | Sản phẩm cha |
| `sku_code` | varchar | UK | Mã SKU duy nhất toàn hệ thống |
| `price` | decimal | | Giá bán |
| `stock` | int | | Số lượng tồn kho |
| `version` | int | | Optimistic lock — tránh race condition khi trừ stock |

### 4.5 `product_images`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `product_id` | bigint | FK → products | Sản phẩm |
| `url` | varchar | | URL hình ảnh sản phẩm |

### 4.6 `product_attributes`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `product_id` | bigint | FK → products | Sản phẩm |
| `attr_name` | varchar | | Tên thuộc tính: Màu sắc, Kích cỡ |
| `attr_value` | varchar | | Giá trị: Đỏ, XL |

### 4.7 `product_favorites` (bảng liên kết)
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `user_id` | bigint | FK → users | User yêu thích |
| `product_id` | bigint | FK → products | Sản phẩm được yêu thích |

### 4.8 `product_questions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `product_id` | bigint | FK → products | Sản phẩm được hỏi |
| `user_id` | bigint | FK → users | Người hỏi |
| `content` | text | | Nội dung câu hỏi |

### 4.9 `product_answers`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `question_id` | bigint | FK → product_questions | Câu hỏi được trả lời |
| `shop_id` | bigint | FK → shops | Shop trả lời |
| `content` | text | | Nội dung câu trả lời |

### 4.10 `shop_followers` (bảng liên kết)
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `user_id` | bigint | FK → users | User theo dõi |
| `shop_id` | bigint | FK → shops | Shop được theo dõi |

---

## 5. module-cart (3 entities)

> Giỏ hàng per-user. Cross-ref `sku_id` → `catalog.skus`.

### 5.1 `carts`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID giỏ hàng |
| `user_id` | bigint | FK → users | Mỗi user có 1 giỏ hàng |

### 5.2 `cart_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `cart_id` | bigint | FK → carts | Giỏ hàng chứa item |
| `sku_id` | bigint | Logical FK → skus | SKU sản phẩm (cross-module ref) |
| `quantity` | int | | Số lượng |

### 5.3 `saved_cart_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `cart_id` | bigint | FK → carts | Giỏ hàng |
| `sku_id` | bigint | Logical FK → skus | SKU đã lưu lại để mua sau |
| `quantity` | int | | Số lượng |

---

## 6. module-order (6 entities)

> Vòng đời đơn hàng: PENDING → CONFIRMED → PACKED → SHIPPING → DELIVERED → COMPLETED.

### 6.1 `orders`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID đơn hàng |
| `user_id` | bigint | FK → users | Người đặt hàng |
| `shop_id` | bigint | Logical FK → shops | Shop bán hàng |
| `status` | varchar | | Trạng thái vòng đời đơn hàng |
| `total_amount` | decimal | | Tổng tiền đơn hàng |
| `idempotency_key` | varchar | UK | Key chống tạo đơn trùng (duplicate prevention) |

### 6.2 `order_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | FK → orders | Đơn hàng chứa item |
| `sku_id` | bigint | Logical FK → skus | SKU tại thời điểm đặt |
| `product_name` | varchar | | Snapshot tên sản phẩm (không thay đổi theo catalog) |
| `unit_price` | decimal | | Snapshot giá tại thời điểm đặt |
| `quantity` | int | | Số lượng đặt |

### 6.3 `order_history`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | FK → orders | Đơn hàng |
| `from_status` | varchar | | Trạng thái trước khi chuyển |
| `to_status` | varchar | | Trạng thái sau khi chuyển |

### 6.4 `shipments`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | FK → orders | Đơn hàng được vận chuyển |
| `tracking_number` | varchar | | Mã vận đơn |
| `carrier` | varchar | | Đơn vị vận chuyển: GHN, GHTK, Viettel Post |

### 6.5 `invoices`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | FK → orders | Đơn hàng |
| `file_url` | varchar | | URL file hóa đơn PDF |

### 6.6 `order_tips`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | FK → orders | Đơn hàng |
| `user_id` | bigint | FK → users | Người tip |
| `amount` | decimal | | Số tiền tip cho shipper/driver |

---

## 7. module-returns (4 entities)

> Khiếu nại và hoàn trả đơn hàng.

### 7.1 `order_disputes`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | Logical FK → orders | Đơn hàng bị khiếu nại |
| `user_id` | bigint | FK → users | Người khiếu nại |
| `reason` | varchar | | Lý do: WRONG_ITEM, DAMAGED, NOT_RECEIVED |
| `status` | varchar | | Trạng thái: OPEN, INVESTIGATING, RESOLVED |

### 7.2 `order_dispute_messages`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `dispute_id` | bigint | FK → order_disputes | Khiếu nại liên quan |
| `sender_id` | bigint | FK → users | Người gửi tin nhắn |
| `content` | text | | Nội dung tin nhắn trao đổi |

### 7.3 `order_returns`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `order_id` | bigint | Logical FK → orders | Đơn hàng cần hoàn trả |
| `user_id` | bigint | FK → users | Người yêu cầu hoàn trả |
| `status` | varchar | | Trạng thái: REQUESTED, APPROVED, SHIPPED_BACK, REFUNDED |

### 7.4 `order_return_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `return_id` | bigint | FK → order_returns | Yêu cầu hoàn trả |
| `order_item_id` | bigint | Logical FK → order_items | Item cụ thể cần trả |
| `quantity` | int | | Số lượng trả |

---

## 8. module-merchant (4 entities)

> Onboarding merchant, quản lý payout và import sản phẩm hàng loạt.

### 8.1 `merchants`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User đăng ký làm merchant |
| `shop_id` | bigint | Logical FK → shops | Shop do merchant quản lý |
| `business_name` | varchar | | Tên doanh nghiệp/hộ kinh doanh |
| `status` | varchar | | Trạng thái: PENDING, ACTIVE, SUSPENDED |

### 8.2 `merchant_payouts`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `merchant_id` | bigint | FK → merchants | Merchant yêu cầu rút tiền |
| `amount` | decimal | | Số tiền rút |
| `status` | varchar | | Trạng thái: PENDING, PROCESSING, COMPLETED, FAILED |

### 8.3 `shipping_methods`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `shop_id` | bigint | Logical FK → shops | Shop cấu hình phương thức vận chuyển |
| `name` | varchar | | Tên: "Giao hàng nhanh", "Tiết kiệm" |
| `base_fee` | decimal | | Phí vận chuyển cơ bản |

### 8.4 `bulk_import_jobs`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `merchant_id` | bigint | FK → merchants | Merchant thực hiện import |
| `file_url` | varchar | | URL file CSV/Excel upload |
| `status` | varchar | | Trạng thái: QUEUED, PROCESSING, COMPLETED, FAILED |
| `total_rows` | int | | Tổng số dòng trong file import |

---

## 9. module-driver (7 entities)

> Tài xế, phương tiện, công việc dispatch, thu nhập, incentive. `driver_jobs.ref_id` là polymorphic FK.

### 9.1 `drivers`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User đăng ký làm tài xế |
| `license_number` | varchar | | Số giấy phép lái xe |
| `status` | varchar | | Trạng thái: PENDING, ACTIVE, SUSPENDED |
| `is_online` | boolean | | Tài xế đang online nhận cuốc |

### 9.2 `vehicles`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `driver_id` | bigint | FK → drivers | Tài xế sở hữu |
| `type` | varchar | | Loại: MOTORBIKE, CAR, TRUCK |
| `plate_number` | varchar | | Biển số xe |

### 9.3 `driver_jobs`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `driver_id` | bigint | FK → drivers | Tài xế được giao |
| `type` | varchar | | Loại công việc: RIDE, FOOD_DELIVERY, PARCEL |
| `ref_id` | bigint | Polymorphic FK | ID tham chiếu đến ride/food_order/parcel tương ứng |
| `status` | varchar | | Trạng thái: ASSIGNED, ACCEPTED, PICKING, DELIVERING, DONE |

### 9.4 `driver_earnings`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `driver_id` | bigint | FK → drivers | Tài xế |
| `job_id` | bigint | FK → driver_jobs | Công việc tạo ra thu nhập |
| `amount` | decimal | | Số tiền kiếm được |
| `type` | varchar | | Loại thu nhập: BASE_FARE, TIP, BONUS |

### 9.5 `driver_incentives`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `name` | varchar | | Tên chương trình: "Hoàn thành 20 cuốc" |
| `type` | varchar | | Loại: TRIP_COUNT, REVENUE_TARGET, STREAK |
| `reward_amount` | decimal | | Tiền thưởng khi hoàn thành |

### 9.6 `driver_incentive_progress`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `driver_id` | bigint | FK → drivers | Tài xế |
| `incentive_id` | bigint | FK → driver_incentives | Chương trình incentive |
| `current_value` | int | | Giá trị hiện tại (số cuốc đã hoàn thành...) |
| `completed` | boolean | | Đã đạt mục tiêu chưa |

### 9.7 `driver_location_history`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `driver_id` | bigint | FK → drivers | Tài xế |
| `latitude` | decimal | | Vĩ độ GPS |
| `longitude` | decimal | | Kinh độ GPS |

---

## 10. module-ride (5 entities)

> Đặt xe, điểm dừng, tracking GPS, đánh giá. Dùng `idempotency_key` chống duplicate.

### 10.1 `rides`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Khách đặt xe |
| `status` | varchar | | Trạng thái: REQUESTED, MATCHED, IN_PROGRESS, COMPLETED, CANCELLED |
| `estimated_fare` | decimal | | Giá ước tính trước khi đi |
| `actual_fare` | decimal | | Giá thực tế sau khi hoàn thành |
| `idempotency_key` | varchar | UK | Chống tạo chuyến xe trùng lặp |

### 10.2 `ride_stops`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `ride_id` | bigint | FK → rides | Chuyến xe |
| `stop_order` | int | | Thứ tự điểm dừng (1 = điểm đón, N = điểm trả) |
| `latitude` | decimal | | Vĩ độ |
| `longitude` | decimal | | Kinh độ |

### 10.3 `ride_locations`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `ride_id` | bigint | FK → rides | Chuyến xe |
| `latitude` | decimal | | Vĩ độ GPS realtime |
| `longitude` | decimal | | Kinh độ GPS realtime |

### 10.4 `ride_ratings`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `ride_id` | bigint | FK → rides | Chuyến xe được đánh giá |
| `user_id` | bigint | FK → users | Người đánh giá |
| `stars` | int | | Số sao (1-5) |

### 10.5 `parcels`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người gửi hàng |
| `status` | varchar | | Trạng thái: CREATED, PICKED_UP, IN_TRANSIT, DELIVERED |
| `weight` | decimal | | Cân nặng kiện hàng (kg) |
| `idempotency_key` | varchar | UK | Chống tạo đơn gửi hàng trùng |

---

## 11. module-food (13 entities)

> Module lớn nhất hệ thống. Nhà hàng, menu, tùy chọn món, đặt đồ ăn, đặt nhóm, khuyến mãi.

### 11.1 `cuisines`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `name` | varchar | UK | Tên loại ẩm thực: Việt Nam, Nhật Bản, Hàn Quốc |

### 11.2 `restaurants`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `owner_user_id` | bigint | FK → users | User sở hữu nhà hàng |
| `name` | varchar | | Tên nhà hàng |
| `status` | varchar | | Trạng thái: ACTIVE, INACTIVE, SUSPENDED |

### 11.3 `restaurant_cuisines` (bảng liên kết N-N)
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `restaurant_id` | bigint | FK → restaurants | Nhà hàng |
| `cuisine_id` | bigint | FK → cuisines | Loại ẩm thực |

### 11.4 `restaurant_favorites` (bảng liên kết)
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `user_id` | bigint | FK → users | User yêu thích |
| `restaurant_id` | bigint | FK → restaurants | Nhà hàng được yêu thích |

### 11.5 `menus`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `restaurant_id` | bigint | FK → restaurants | Nhà hàng sở hữu menu |
| `name` | varchar | | Tên menu: "Bữa sáng", "Combo trưa" |

### 11.6 `menu_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `menu_id` | bigint | FK → menus | Menu chứa món |
| `name` | varchar | | Tên món ăn |
| `price` | decimal | | Giá món |

### 11.7 `menu_options`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `menu_item_id` | bigint | FK → menu_items | Món ăn có tùy chọn |
| `name` | varchar | | Nhóm tùy chọn: "Size", "Topping", "Đường" |

### 11.8 `menu_option_values`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `option_id` | bigint | FK → menu_options | Nhóm tùy chọn cha |
| `value` | varchar | | Giá trị: "Lớn", "Trân châu", "50% đường" |
| `extra_price` | decimal | | Phí thêm cho tùy chọn này |

### 11.9 `food_orders`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người đặt |
| `restaurant_id` | bigint | FK → restaurants | Nhà hàng nhận đơn |
| `status` | varchar | | Trạng thái: PENDING, PREPARING, READY, DELIVERING, DELIVERED |
| `total_amount` | decimal | | Tổng tiền đơn |

### 11.10 `food_order_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `food_order_id` | bigint | FK → food_orders | Đơn hàng food |
| `menu_item_id` | bigint | FK → menu_items | Món ăn được chọn |
| `quantity` | int | | Số lượng |

### 11.11 `food_order_item_options`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `food_order_item_id` | bigint | FK → food_order_items | Item trong đơn |
| `option_value_id` | bigint | FK → menu_option_values | Tùy chọn đã chọn (size, topping...) |

### 11.12 `group_food_orders`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `host_user_id` | bigint | FK → users | Người tạo đơn nhóm |
| `join_code` | varchar | UK | Mã tham gia nhóm, unique |

### 11.13 `group_food_order_participants`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `group_order_id` | bigint | FK → group_food_orders | Đơn nhóm |
| `user_id` | bigint | FK → users | Thành viên tham gia |

### 11.14 `food_promotions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `restaurant_id` | bigint | FK → restaurants | Nhà hàng tạo khuyến mãi |
| `title` | varchar | | Tiêu đề khuyến mãi |
| `discount_percent` | decimal | | Phần trăm giảm giá |

---

## 12. module-payment (7 entities)

> Thanh toán đa cổng (VNPay, MoMo, ZaloPay, Wallet, COD). `ref_type+ref_id` là polymorphic ref.

### 12.1 `payments`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người thanh toán |
| `ref_type` | varchar | | Loại đối tượng: ORDER, RIDE, FOOD_ORDER |
| `ref_id` | bigint | Polymorphic FK | ID đối tượng thanh toán (order/ride/food_order) |
| `amount` | decimal | | Số tiền thanh toán |
| `payment_method` | varchar | | Phương thức: VNPAY, MOMO, ZALOPAY, WALLET, COD |
| `status` | varchar | | Trạng thái: PENDING, SUCCESS, FAILED, REFUNDED |

### 12.2 `transactions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `payment_id` | bigint | FK → payments | Thanh toán liên quan |
| `type` | varchar | | Loại: CHARGE, REFUND, SETTLEMENT |
| `amount` | decimal | | Số tiền giao dịch |

### 12.3 `payment_methods`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User sở hữu |
| `type` | varchar | | Loại: CARD, BANK_ACCOUNT, E_WALLET |
| `last_four` | varchar | | 4 số cuối thẻ/tài khoản (hiển thị cho user) |

### 12.4 `refunds`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `payment_id` | bigint | FK → payments | Thanh toán gốc cần hoàn |
| `amount` | decimal | | Số tiền hoàn |
| `status` | varchar | | Trạng thái: PENDING, PROCESSED, FAILED |

### 12.5 `webhook_events`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `provider` | varchar | | Cổng thanh toán gửi webhook: VNPAY, MOMO |
| `external_id` | varchar | UK | ID giao dịch phía provider, unique để chống xử lý trùng |
| `status` | varchar | | Trạng thái xử lý: RECEIVED, PROCESSED, FAILED |

### 12.6 `payment_retries`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `payment_id` | bigint | FK → payments | Thanh toán cần retry |
| `attempt` | int | | Lần thử thứ mấy |
| `error_code` | varchar | | Mã lỗi từ cổng thanh toán |

---

## 13. module-wallet (4 entities)

> Ví điện tử với optimistic lock (`@Version`). Double-entry logging. QR token cho chuyển tiền.

### 13.1 `wallets`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User sở hữu ví |
| `balance` | decimal | | Số dư hiện tại |
| `currency` | varchar | | Đơn vị tiền tệ: VND, USD |
| `version` | int | | Optimistic lock — tránh race condition khi cập nhật số dư |

### 13.2 `wallet_transactions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `wallet_id` | bigint | FK → wallets | Ví thực hiện giao dịch |
| `type` | varchar | | Loại: TOPUP, PAYMENT, TRANSFER, REFUND, WITHDRAWAL |
| `amount` | decimal | | Số tiền giao dịch |
| `balance_after` | decimal | | Số dư sau giao dịch (audit trail) |

### 13.3 `wallet_limits`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `kyc_tier` | varchar | | Mức KYC: UNVERIFIED, BASIC, FULL |
| `daily_limit` | decimal | | Hạn mức giao dịch/ngày |
| `monthly_limit` | decimal | | Hạn mức giao dịch/tháng |

### 13.4 `wallet_qr_tokens`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `wallet_id` | bigint | FK → wallets | Ví tạo QR |
| `token` | varchar | UK | Token unique nhúng trong mã QR |
| `amount` | decimal | | Số tiền chuyển qua QR |
| `expires_at` | timestamp | | Thời điểm QR hết hạn |

---

## 14. module-promotion (9 entities)

> Voucher, flash sale, loyalty points, banners quảng cáo.

### 14.1 `vouchers`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `code` | varchar | UK | Mã voucher, unique: "SALE50", "FREESHIP" |
| `type` | varchar | | Loại: PERCENTAGE, FIXED_AMOUNT, FREE_SHIPPING |
| `discount_value` | decimal | | Giá trị giảm (% hoặc số tiền cố định) |
| `total_qty` | int | | Tổng số lượng voucher phát hành |
| `used_qty` | int | | Số lượng đã sử dụng |

### 14.2 `user_vouchers`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User nhận voucher |
| `voucher_id` | bigint | FK → vouchers | Voucher được nhận |
| `used` | boolean | | Đã sử dụng chưa |

### 14.3 `promotions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `name` | varchar | | Tên chương trình KM |
| `type` | varchar | | Loại: FLASH_SALE, SEASONAL, CAMPAIGN |
| `status` | varchar | | Trạng thái: DRAFT, ACTIVE, ENDED |

### 14.4 `flash_sales`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `promotion_id` | bigint | FK → promotions | Chương trình KM cha |
| `start_at` | timestamp | | Thời điểm bắt đầu flash sale |
| `end_at` | timestamp | | Thời điểm kết thúc |

### 14.5 `flash_sale_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `flash_sale_id` | bigint | FK → flash_sales | Flash sale |
| `sku_id` | bigint | Logical FK → skus | SKU tham gia flash sale |
| `sale_price` | decimal | | Giá sale |
| `total_stock` | int | | Số lượng hàng dành cho flash sale |

### 14.6 `loyalty_points`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User |
| `balance` | int | | Số điểm tích lũy hiện tại |

### 14.7 `loyalty_rewards`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `name` | varchar | | Tên phần thưởng: "Giảm 50k", "Free ship 1 tuần" |
| `points_required` | int | | Số điểm cần để đổi |

### 14.8 `loyalty_redemptions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User đổi thưởng |
| `reward_id` | bigint | FK → loyalty_rewards | Phần thưởng được đổi |
| `points_spent` | int | | Số điểm đã dùng |

### 14.9 `banners`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `title` | varchar | | Tiêu đề banner quảng cáo |
| `image_url` | varchar | | URL hình ảnh banner |
| `active` | boolean | | Đang hiển thị hay không |

---

## 15. module-review (5 entities)

> Đánh giá sản phẩm, hình ảnh review, shop trả lời, báo cáo vi phạm, vote hữu ích.

### 15.1 `reviews`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người đánh giá |
| `product_id` | bigint | Logical FK → products | Sản phẩm được đánh giá |
| `order_id` | bigint | Logical FK → orders | Đơn hàng liên quan (chỉ review khi đã mua) |
| `stars` | int | | Số sao (1-5) |
| `status` | varchar | | Trạng thái: VISIBLE, HIDDEN, FLAGGED |

### 15.2 `review_images`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `review_id` | bigint | FK → reviews | Review |
| `url` | varchar | | URL hình ảnh đính kèm review |

### 15.3 `review_replies`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `review_id` | bigint | FK → reviews | Review được trả lời |
| `shop_id` | bigint | Logical FK → shops | Shop trả lời review |

### 15.4 `review_reports`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `review_id` | bigint | FK → reviews | Review bị báo cáo |
| `reporter_id` | bigint | FK → users | Người báo cáo |
| `reason` | varchar | | Lý do: SPAM, INAPPROPRIATE, FAKE |

### 15.5 `review_helpful`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `review_id` | bigint | FK → reviews | Review được vote |
| `user_id` | bigint | FK → users | Người vote "hữu ích" |

---

## 16. module-chat (5 entities)

> Chat realtime: hội thoại DIRECT/SUPPORT, tin nhắn với đính kèm, chặn người dùng.

### 16.1 `conversations`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `type` | varchar | | Loại: DIRECT (1-1), SUPPORT (hỗ trợ), GROUP |

### 16.2 `conversation_participants`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `conversation_id` | bigint | FK → conversations | Hội thoại |
| `user_id` | bigint | FK → users | Thành viên tham gia |

### 16.3 `messages`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `conversation_id` | bigint | FK → conversations | Hội thoại chứa tin nhắn |
| `sender_id` | bigint | FK → users | Người gửi |
| `content` | text | | Nội dung tin nhắn |
| `recalled` | boolean | | Tin nhắn đã bị thu hồi (hiển thị "đã thu hồi") |

### 16.4 `message_attachments`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `message_id` | bigint | FK → messages | Tin nhắn đính kèm file |
| `file_url` | varchar | | URL file đính kèm (ảnh, video, tài liệu) |

### 16.5 `chat_blocks`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `blocker_id` | bigint | FK → users | Người chặn |
| `blocked_id` | bigint | FK → users | Người bị chặn |

---

## 17. module-notification (3 entities)

> Thông báo đa kênh (PUSH/EMAIL/SMS), cài đặt ưu tiên, lịch Do Not Disturb.

### 17.1 `notifications`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người nhận thông báo |
| `type` | varchar | | Loại: ORDER_UPDATE, PROMOTION, SYSTEM |
| `title` | varchar | | Tiêu đề thông báo |
| `is_read` | boolean | | Đã đọc chưa |
| `ref_type` | varchar | | Polymorphic — loại đối tượng liên quan: ORDER, RIDE |
| `ref_id` | bigint | | Polymorphic — ID đối tượng liên quan |

### 17.2 `notification_preferences`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User |
| `channel` | varchar | | Kênh: PUSH, EMAIL, SMS |
| `enabled` | boolean | | Bật/tắt kênh thông báo |

### 17.3 `notification_dnd_schedules`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User |
| `start_time` | time | | Giờ bắt đầu "Không làm phiền" |
| `end_time` | time | | Giờ kết thúc "Không làm phiền" |

---

## 18. module-search (2 entities)

> Lịch sử tìm kiếm và từ khóa trending. Full-text search qua Qdrant vector DB.

### 18.1 `search_history`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User tìm kiếm |
| `keyword` | varchar | | Từ khóa đã tìm |
| `searched_at` | timestamp | | Thời điểm tìm kiếm |

### 18.2 `trending_keywords`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `keyword` | varchar | UK | Từ khóa trending, unique |
| `score` | int | | Điểm trending (càng cao càng hot) |
| `trending_date` | date | | Ngày thống kê trending |

---

## 19. module-ai (6 entities)

> AI chatbot sessions, fraud detection. `fraud_alerts.payment_id` cross-ref `payment.payments`.

### 19.1 `ai_sessions`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User tương tác với AI |
| `status` | varchar | | Trạng thái: ACTIVE, CLOSED |

### 19.2 `ai_messages`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `session_id` | bigint | FK → ai_sessions | Phiên chat AI |
| `role` | varchar | | Vai trò: USER, ASSISTANT, SYSTEM |
| `content` | text | | Nội dung tin nhắn |
| `token_count` | int | | Số token tiêu thụ (theo dõi chi phí API) |

### 19.3 `ai_feedback`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `message_id` | bigint | FK → ai_messages | Tin nhắn AI được đánh giá |
| `feedback` | varchar | | Phản hồi: HELPFUL, NOT_HELPFUL, THUMBS_UP, THUMBS_DOWN |

### 19.4 `faq_documents`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `title` | varchar | | Tiêu đề tài liệu FAQ |
| `source_url` | varchar | | URL nguồn tài liệu gốc |

### 19.5 `fraud_alerts`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User bị nghi ngờ gian lận |
| `payment_id` | bigint | Logical FK → payments | Giao dịch bị cảnh báo |
| `decision` | varchar | | Quyết định: ALLOW, BLOCK, REVIEW |

### 19.6 `fraud_feature_logs`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | User |
| `amount` | decimal | | Số tiền giao dịch (feature cho mô hình ML) |
| `device_fp_hash` | varchar | | Hash device fingerprint (phát hiện thiết bị lạ) |

---

## 20. module-admin (4 entities)

> Cài đặt hệ thống, moderation content, audit log thường và audit log critical.

### 20.1 `admin_settings`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `settings_key` | varchar | UK | Key cài đặt, unique: "MAX_LOGIN_ATTEMPTS", "MAINTENANCE_MODE" |
| `value` | text | | Giá trị cài đặt (có thể là JSON) |

### 20.2 `moderation_items`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `item_type` | varchar | | Loại đối tượng: REVIEW, PRODUCT, MESSAGE |
| `item_id` | bigint | | ID đối tượng cần kiểm duyệt (polymorphic) |
| `status` | varchar | | Trạng thái: PENDING, APPROVED, REJECTED |

### 20.3 `audit_logs`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người thực hiện hành động |
| `action` | varchar | | Hành động: CREATE, UPDATE, DELETE, LOGIN |
| `resource_type` | varchar | | Loại tài nguyên bị tác động: ORDER, USER, PRODUCT |

### 20.4 `audit_logs_critical`
| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| `id` | bigint | PK | ID |
| `user_id` | bigint | FK → users | Người thực hiện |
| `action` | varchar | | Hành động nhạy cảm: PAYOUT_APPROVE, ROLE_CHANGE, BAN_USER |
| `resource_type` | varchar | | Loại tài nguyên |
| `details` | json | | Chi tiết hành động dạng JSON (before/after state, metadata) |

---

> **Tổng kết:** 20 Modules · 106 Entities · Tất cả ID dùng `bigint` (MySQL BIGINT) · Mọi entity kế thừa `BaseEntity` (created_at, updated_at audit fields) · Cross-module references dùng logical FK (không có JPA `@ManyToOne` xuyên module, tuân thủ Bounded Context).
