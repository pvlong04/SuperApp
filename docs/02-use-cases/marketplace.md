# Use Cases — Marketplace Domain

> Mô tả chi tiết các use case chính của trụ Marketplace. Mỗi use case có: actor, precondition, main flow, alternate flow, postcondition, business rule.

---

## 1. Actors

| Actor | Mô tả |
|---|---|
| **Customer** | End user mua hàng |
| **Seller** | Người bán cá nhân hoặc doanh nghiệp |
| **Admin** | Quản trị nội bộ, duyệt sản phẩm, xử lý dispute |
| **CS Agent** | Hỗ trợ khách hàng |
| **Logistics Partner** | Đối tác giao hàng (nội bộ qua Delivery domain, hoặc 3rd-party Year 2+) |
| **System** | Job tự động (auto-cancel, auto-confirm) |

---

## 2. Danh mục Use Case (Use Case Index)

### Customer-facing
- UC-MP-01 — Browse & Discover sản phẩm
- UC-MP-02 — Search sản phẩm
- UC-MP-03 — Xem chi tiết sản phẩm
- UC-MP-04 — Thêm vào giỏ
- UC-MP-05 — **Checkout & Place Order** ⭐
- UC-MP-06 — Theo dõi đơn hàng
- UC-MP-07 — Hủy đơn
- UC-MP-08 — Yêu cầu đổi/trả/hoàn tiền
- UC-MP-09 — Review & Rating
- UC-MP-10 — Áp dụng voucher / mã giảm giá

### Seller-facing
- UC-MP-20 — Đăng ký Seller + KYB
- UC-MP-21 — Quản lý sản phẩm (CRUD, variant, kho)
- UC-MP-22 — Quản lý đơn (xác nhận, đóng gói, bàn giao shipper)
- UC-MP-23 — Tạo chương trình KM / voucher
- UC-MP-24 — Quản lý payout / lịch sử thanh toán
- UC-MP-25 — Trả lời chat / khiếu nại

### Admin
- UC-MP-30 — Duyệt sản phẩm (nội dung, hàng cấm)
- UC-MP-31 — Duyệt seller / KYB
- UC-MP-32 — Xử lý dispute / refund
- UC-MP-33 — Cấu hình category, commission, fee

---

## 3. Chi tiết Use Case quan trọng

### UC-MP-05 — Checkout & Place Order ⭐

**Mục đích:** Customer hoàn tất đặt mua các sản phẩm trong giỏ.

**Actor:** Customer (primary), Seller, module-wallet, module-catalog (stock).

**Precondition:**
- Customer đã đăng nhập.
- Giỏ hàng có ≥ 1 sản phẩm còn hàng.
- Customer có ít nhất 1 địa chỉ giao hàng.

**Postcondition (success):**
- Tạo 1+ đơn hàng (1 đơn/seller).
- Inventory được reserve (giảm tạm số lượng available).
- Tiền được trừ khỏi Wallet hoặc authorize trên thẻ.
- Sự kiện `OrderPlaced` được publish.
- Notification gửi tới Customer + Seller.

**Main Flow:**

1. Customer mở giỏ hàng → bấm "Đặt hàng".
2. Hệ thống hiển thị màn hình Checkout với:
   - Danh sách sản phẩm group theo Seller.
   - Địa chỉ giao mặc định (sửa được).
   - Phương thức vận chuyển + ETA + phí ship cho từng seller.
   - Ô nhập voucher.
   - Phương thức thanh toán: **Wallet (default nếu đủ số dư)**, Card, Bank, COD.
   - Tổng tiền breakdown.
3. Customer chọn voucher → hệ thống validate (chưa dùng, còn hiệu lực, đủ điều kiện).
4. Customer xác nhận "Đặt hàng".
5. Hệ thống xử lý **trong cùng 1 transaction** (Modular Monolith):
   - Bước 1: `catalog.Sku` — check stock + optimistic lock (`@Version`).
   - Bước 2: Tính giá + áp voucher (`promotion` module).
   - Bước 3: Thanh toán:
     - Nếu Wallet: gọi `wallet` module debit → tạo `wallet_transaction`.
     - Nếu VNPay/MoMo: tạo `payment` (status=PENDING) → redirect gateway.
   - Bước 4: `order.Order.create(...)` — persist order + `order_items` snapshot.
   - Bước 5: Publish Spring `ApplicationEvent` cho notification module.
6. Notification gửi (module-notification listen Spring Event):
   - Customer: "Đặt hàng thành công, mã #XXX".
   - Seller: push notification "Có đơn mới".

**Alternate Flows:**

- **A1. Hết hàng giữa chừng:** Inventory.reserve fail → hiển thị "Sản phẩm Y đã hết hàng, vui lòng cập nhật giỏ" → quay lại bước 2.
- **A2. Voucher không hợp lệ:** hiển thị lý do (hết hạn, đã dùng, không đủ điều kiện) → bỏ voucher, recalculate.
- **A3. Wallet không đủ:** gợi ý topup → mở flow UC-FT-Topup; sau topup quay lại checkout.
- **A4. Payment fail (card decline):** rollback reserve, hiển thị error, gợi ý phương thức khác.
- **A5. PSP timeout sau khi Order.create thành công:** Saga compensation — release inventory, refund nếu đã debit wallet, set order `FAILED`.

**Business Rules:**

- BR-MP-05.1: Mỗi seller = 1 đơn riêng (split order).
- BR-MP-05.2: Voucher chỉ apply cho seller áp dụng + còn quota.
- BR-MP-05.3: COD chỉ áp dụng cho đơn ≤ 5 triệu VND và customer KYC level ≥ 1.
- BR-MP-05.4: Reserve inventory có TTL = 15 phút; sau TTL nếu chưa thanh toán xong → release.
- BR-MP-05.5: Order ở trạng thái `PENDING` tối đa 24h chờ seller xác nhận; quá → auto-cancel + refund.

**NFR liên quan:**
- p99 < 2s end-to-end.
- Idempotency key bắt buộc trên POST /orders.
- Mọi failure phải có log + alert.

---

### UC-MP-06 — Theo dõi đơn hàng

**Actor:** Customer.

**Flow tóm tắt:**
1. Customer vào "Đơn của tôi".
2. Hệ thống hiển thị list đơn + trạng thái.
3. Chọn đơn → màn hình detail: timeline trạng thái, thông tin shipper, in-app chat với seller.
4. Khi đơn ở giai đoạn giao hàng → hiển thị bản đồ real-time (qua Delivery domain).

**Business Rules:**
- Trạng thái đơn: `PENDING` → `CONFIRMED` → `PACKED` → `SHIPPING` → `DELIVERED` → `COMPLETED` (theo `order.Order` entity trong codebase).
- Customer có thể chat đến khi đơn `COMPLETED + 7 ngày`.

---

### UC-MP-07 — Hủy đơn

**Quy tắc:**
- Trước `CONFIRMED`: customer hủy không phí, refund full ngay.
- Sau `CONFIRMED`, trước `PACKED`: customer hủy được, refund full nhưng có thể bị giảm điểm reliability.
- Sau `PACKED`: cần seller approve.
- Sau `PICKED_UP`: không thể hủy, chuyển flow trả hàng (UC-MP-08).

---

### UC-MP-08 — Yêu cầu đổi / trả / hoàn tiền

**Trigger window:** Trong 7 ngày kể từ `DELIVERED`.

**Flow tóm tắt:**
1. Customer chọn đơn → "Yêu cầu trả hàng".
2. Chọn lý do (sai sản phẩm, hỏng, không đúng mô tả...) + upload ảnh/video.
3. Hệ thống tạo `ReturnRequest` trạng thái `PENDING_REVIEW`.
4. Seller có 48h để chấp nhận / từ chối / counter-offer.
5. Nếu Seller từ chối → escalate Admin (UC-MP-32).
6. Nếu chấp nhận → tạo lịch pick-up qua Delivery domain.
7. Khi hàng về kho seller (hoặc warehouse trung gian) → trigger refund.
8. Refund:
   - Nếu pay bằng Wallet → credit ngay vào Wallet.
   - Nếu pay bằng card → refund qua PSP (3–7 ngày).

**Business Rule:**
- Hàng dùng quá 7 ngày, đồ tươi sống, đồ in theo yêu cầu → không return.
- Customer có > 3 yêu cầu return / tháng bị flag risk.

---

### UC-MP-20 — Đăng ký Seller + KYB

**Actor:** Seller, Admin, KYC Service.

**Precondition:** Đã có user account level KYC ≥ 1.

**Flow:**
1. Seller bấm "Trở thành người bán".
2. Chọn loại: Cá nhân / Hộ kinh doanh / Doanh nghiệp.
3. Nhập thông tin: tên shop, mô tả, địa chỉ, ngân hàng nhận payout.
4. Upload tài liệu: CCCD (cá nhân) / GPKD (doanh nghiệp).
5. Hệ thống gọi KYC service để verify tài liệu (OCR + AML check).
6. Trạng thái: `PENDING_REVIEW` → Admin duyệt thủ công nếu KYC chỉ pass partial.
7. Khi `APPROVED` → seller có thể đăng sản phẩm.

**Business Rule:**
- Cá nhân: bán tối đa 50 triệu/tháng. Vượt phải nâng cấp hộ kinh doanh.
- Doanh nghiệp: yêu cầu GPKD còn hiệu lực + tài khoản ngân hàng đứng tên DN.
- Hàng giả / hàng cấm: ban vĩnh viễn.

---

## 4. State Diagram — Order (theo entity hiện tại)

```
[ DRAFT (cart) ]
       │ checkout
       ▼
[ PENDING ] ──auto cancel──> [ CANCELLED ]
       │ seller confirm
       ▼
[ CONFIRMED ] ──customer cancel──> [ CANCELLED ]
       │ seller pack
       ▼
[ PACKED ]
       │ shipper pickup
       ▼
[ SHIPPING ]
       │ delivered
       ▼
[ DELIVERED ]
       │ confirm received
       ▼
[ COMPLETED ]
```

> Lưu ý: Trạng thái được track qua `order_history` (from_status → to_status).
> Returns/Disputes xử lý qua module `returns` riêng biệt.

---

## 5. Events (Spring ApplicationEvent)

> **Lưu ý:** Hệ thống hiện tại là **Modular Monolith** (1 Spring Boot app), KHÔNG dùng Kafka.
> Các module giao tiếp qua **Spring ApplicationEvent** (in-process) và **method call** qua API interface.

| Event | Publisher (module) | Listener (module) |
|---|---|---|
| OrderPlacedEvent | order | notification, promotion |
| OrderConfirmedEvent | order | notification |
| OrderShippedEvent | order | notification |
| OrderDeliveredEvent | order | notification, review (enable review) |
| PaymentCompletedEvent | payment | order, wallet, notification |
| WebhookReceivedEvent | payment | payment (process callback) |

---

## 6. Modules liên quan (Modular Monolith)

> Tất cả là **modules trong cùng 1 Spring Boot app**, KHÔNG phải microservices riêng biệt.

| Module | Package | Trách nhiệm chính |
|---|---|---|
| `catalog` | `module.catalog` | Category, Shop, Product, SKU (10 entities), stock management |
| `cart` | `module.cart` | Cart per-user, saved-for-later (3 entities) |
| `order` | `module.order` | Order lifecycle, order_items snapshot, shipment (6 entities) |
| `payment` | `module.payment` | Multi-gateway, webhook, refund (7 entities) |
| `promotion` | `module.promotion` | Voucher, flash sale, loyalty (9 entities) |
| `merchant` | `module.merchant` | Merchant onboarding, payout (4 entities) |
| `review` | `module.review` | Rating, images, reply, report (5 entities) |
| `returns` | `module.returns` | Dispute, returns, admin resolution (4 entities) |
| `search` | `module.search` | FTS + Qdrant vector search (2 entities) |
| `ai` | `module.ai` | Recommendations, chatbot (6 entities) |

Chi tiết entity schema xem tại `04-domain-design/entities.md`.
