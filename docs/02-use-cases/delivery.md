# Use Cases — Delivery Domain

> Mô tả use case của trụ Delivery: giao đồ ăn (Food), gọi xe (Ride), gửi đồ (Parcel). Khác Marketplace ở chỗ **real-time** + **supply-demand matching**.

---

## 1. Actors

| Actor | Mô tả |
|---|---|
| **Customer** | Người đặt món / đặt xe / gửi đồ |
| **Driver** | Tài xế (bike, car, van) — sở hữu app riêng |
| **Restaurant / Store** | Nhà hàng nhận đơn food |
| **Dispatch System** | Engine matching tự động |
| **Admin / Ops** | Quản lý driver pool, restaurant onboarding, dispute |
| **Geo Provider** | Map (Google Maps / Mapbox / OSM) — qua adapter |

---

## 2. Danh mục Use Case

### Customer
- UC-DL-01 — Đặt đồ ăn (Food order)
- UC-DL-02 — Gọi xe (Ride hailing)
- UC-DL-03 — Gửi đồ (Parcel)
- UC-DL-04 — Quote giá realtime
- UC-DL-05 — Theo dõi real-time
- UC-DL-06 — Hủy chuyến / đơn
- UC-DL-07 — Chat / Call ẩn danh với Driver
- UC-DL-08 — Tip cho Driver
- UC-DL-09 — Rating Driver + Restaurant
- UC-DL-10 — Schedule (đặt trước) — Phase 4

### Driver
- UC-DL-20 — Đăng ký + onboarding (KYC, GPLX, giấy xe)
- UC-DL-21 — Online / Offline / Break
- UC-DL-22 — Nhận đơn (auto-assign / cherry-pick tùy thị trường)
- UC-DL-23 — Điều hướng đến pick-up + drop-off
- UC-DL-24 — Bắt đầu / Hoàn tất chuyến
- UC-DL-25 — Báo cáo sự cố
- UC-DL-26 — Xem thu nhập / rút tiền (qua Wallet)

### Restaurant
- UC-DL-40 — Đăng ký + KYB
- UC-DL-41 — Quản lý menu + giờ mở cửa
- UC-DL-42 — Nhận / từ chối / chuẩn bị đơn
- UC-DL-43 — Xem báo cáo doanh thu / payout

### Admin
- UC-DL-60 — Quản lý dispatch zone / surge config
- UC-DL-61 — Xem dashboard real-time (active drivers, orders, surge heatmap)
- UC-DL-62 — Xử lý dispute (no-show, hủy bất thường)

---

## 3. Chi tiết Use Case ⭐

### UC-DL-01 — Đặt đồ ăn

**Actor:** Customer, Restaurant, Driver, Dispatch.

**Precondition:**
- Customer logged in, có địa chỉ giao.
- Có >= 1 restaurant online trong bán kính cấu hình (mặc định 5km).

**Main Flow:**

1. Customer mở tab "Food" -> hệ thống hiện danh sách restaurant gần (sort theo distance / rating / promotion).
2. Customer chọn restaurant -> xem menu -> thêm món vào giỏ.
3. Customer review giỏ -> "Đặt đơn".
4. Quote: hệ thống tính total = food cost + delivery fee + surge + small order fee - voucher.
5. Customer chọn phương thức thanh toán (Wallet default).
6. Customer xác nhận -> tạo `FoodOrder` trạng thái `PENDING`.
7. Notification -> restaurant nhận đơn (có 60s accept).
8. Restaurant accept -> trạng thái `CONFIRMED` -> bắt đầu `PREPARING`.
9. **Parallel:** Dispatch engine tìm driver theo logic UC-DL-22.
10. Khi chuẩn bị xong -> Driver đến pickup -> trạng thái `ASSIGNED`.
11. Driver bấm "Đã nhận hàng" -> trạng thái `PICKED_UP`.
12. Driver tới nơi -> bấm "Đã giao" -> trạng thái `DELIVERED` -> Customer xác nhận hoặc auto-confirm sau 10 phút.
13. Settle cho restaurant + driver.

> **FoodOrderStatus enum thực tế:** `PENDING` -> `CONFIRMED` -> `PREPARING` -> `ASSIGNED` -> `PICKED_UP` -> `DELIVERED` | `CANCELLED`

**Alternate Flows:**

- A1. Restaurant không accept trong 60s -> tự reject -> Customer được thông báo + hoàn tiền.
- A2. Restaurant out-of-stock món -> đề xuất món thay thế hoặc hủy đơn (refund).
- A3. Không tìm được driver trong 5 phút -> mở rộng bán kính / tăng surge -> nếu vẫn không có sau 10 phút -> hủy đơn + refund + voucher xin lỗi.
- A4. Driver hủy giữa chừng -> re-dispatch + thông báo customer.
- A5. Customer hủy trước khi restaurant accept -> refund full. Sau accept -> trừ phí món đã chuẩn bị.

**Business Rules:**
- BR-DL-01.1: Restaurant online phải có giờ mở cửa khớp + đủ pin GPS POS.
- BR-DL-01.2: Surge tối đa x2.5, theo zone.
- BR-DL-01.3: Free delivery cap = 30k VND, vượt là customer trả.
- BR-DL-01.4: Tip không bắt buộc, vào Wallet driver ngay khi giao xong.

---

### UC-DL-02 — Gọi xe (Ride)

**Khác Food ở chỗ:**
- Không có "restaurant" — chỉ pickup -> drop-off.
- ETA quote dựa trên route + traffic.
- Customer có thể chọn loại xe: bike, car-4, car-7.
- Có "share ride" optional (Year 2).

**Flow tóm tắt:**
1. Customer pin point pickup + drop-off trên map.
2. Quote giá + ETA + danh sách loại xe.
3. Customer chọn loại + "Đặt xe".
4. Dispatch matching driver gần nhất phù hợp (UC-DL-22).
5. Driver accept -> hiển thị biển số, ảnh driver, ETA tới pickup.
6. Customer + Driver in-app chat / call ẩn danh.
7. Driver tới pickup -> bấm "Đón khách" -> trip start.
8. Tới drop-off -> "Kết thúc chuyến" -> thanh toán + rating.

> **RideStatus enum thực tế:** `PENDING` -> `MATCHING` -> `MATCHED` -> `ARRIVED` -> `IN_PROGRESS` -> `COMPLETED` | `CANCELLED`

**Quy tắc đặc biệt:**
- Pickup window: 5 phút sau driver tới, không thấy khách -> driver được phép no-show + tính phí 50% (customer KYC >= 1).
- Bike: max 1 hành khách.

---

### UC-DL-22 — Driver Matching (Dispatch logic) ⭐

**Mục đích:** Chọn driver phù hợp nhất cho 1 đơn / chuyến.

**Input:**
- Order: pickup location, drop-off, type (food/ride/parcel), priority, customer tier.
- Available driver pool trong bán kính (15s update).

**Scoring formula (cấu hình được):**
```
score = w1 * (1 / distance_to_pickup)
      + w2 * driver_rating
      + w3 * acceptance_rate
      + w4 * completion_rate
      + w5 * tier_match
      - w6 * recent_assignment_load
```

**Flow:**

1. Order vào queue dispatch của zone tương ứng.
2. Engine fetch top-K candidate (default K=5) sắp xếp theo score.
3. Gửi notification offer cho candidate #1 (TTL 12s).
4. Driver accept trong TTL -> assigned.
5. Driver reject hoặc timeout -> offer cho candidate #2, lặp lại đến K.
6. Hết K không có ai -> re-fetch + mở rộng bán kính -> retry tối đa 3 vòng.
7. Hết 3 vòng vẫn fail -> escalate "no-driver-found" -> trigger UC-DL-01 A3.

**Mô hình triển khai (Modular Monolith):**
- Geospatial index dùng **Redis GEO** (GEOADD/GEORADIUS/GEOREM).
- Driver cập nhật vị trí mỗi 5s qua REST API (POST /driver/location).
- Dispatch logic nằm trong `module.driver.service` — gọi trực tiếp từ ride/food module.
- Job offer gửi qua **WebSocket** (/ws/v1/driver/jobs).

**NFR:**
- p99 thời gian từ "đặt đơn" đến "có driver accept": < 30s.
- Có thể chạy multi-region active-active.

---

### UC-DL-20 — Driver Onboarding

**Bước:**
1. Đăng ký tài khoản driver qua Driver App.
2. eKYC chuyên biệt: CCCD + GPLX + đăng ký xe + bảo hiểm xe.
3. Background check (qua đối tác).
4. Training online + quiz.
5. Admin duyệt -> active, được nhận đơn.

**Quy tắc:**
- Driver phải nâng cấp KYC để rút tiền > 5 triệu/ngày.
- Vi phạm SLA 3 lần / tháng -> cảnh báo; 6 lần -> suspend.

---

## 4. State Diagrams

### Food Order (FoodOrderStatus enum)
```
[ PENDING ] ---60s no accept---> [ CANCELLED ]
     | restaurant accept
     v
[ CONFIRMED ] --> [ PREPARING ]
                       | driver assigned
                       v
                 [ ASSIGNED ]
                       | driver picked up
                       v
                 [ PICKED_UP ]
                       | delivered
                       v
                 [ DELIVERED ]
```

### Ride Trip (RideStatus enum)
```
[ PENDING ] --> [ MATCHING ] --> [ MATCHED ]
                                      | driver arrives at pickup
                                      v
                                 [ ARRIVED ]
                                      | trip starts
                                      v
                                 [ IN_PROGRESS ]
                                      | drop-off
                                      v
                                 [ COMPLETED ]
```

---

## 5. Events (Spring ApplicationEvent)

> **Lưu ý:** Hệ thống là **Modular Monolith** (1 Spring Boot app). KHÔNG dùng Kafka.
> Các module giao tiếp qua **Spring ApplicationEvent** và **method call** nội bộ.

| Event | Publisher (module) | Listener (module) |
|---|---|---|
| FoodOrderCreatedEvent | food | driver (trigger dispatch), notification |
| RideRequestedEvent | ride | driver (trigger dispatch), notification |
| DriverAssignedEvent | driver | food/ride, notification |
| DriverLocationUpdatedEvent | driver | ride (save ride_locations) |
| TripCompletedEvent | ride/food | payment, notification, driver (earnings) |
| TripCancelledEvent | ride/food | payment (refund), notification |

---

## 6. Modules liên quan (Modular Monolith)

> Tất cả là **modules trong cùng 1 Spring Boot app**, KHÔNG phải microservices riêng biệt.

| Module | Package | Trách nhiệm |
|---|---|---|
| `ride` | `module.ride` | Ride booking, multi-stop, GPS tracking, rating, parcel (5 entities) |
| `food` | `module.food` | Restaurant, menu, food orders, group order (13 entities) |
| `driver` | `module.driver` | Driver profile, vehicles, job dispatch, earnings, incentive (7 entities) |
| `payment` | `module.payment` | Payment processing, webhook, refund (7 entities) |
| `wallet` | `module.wallet` | Digital wallet, driver balance credit (4 entities) |
| `notification` | `module.notification` | Push/Email/SMS multi-channel (3 entities) |

**Infrastructure:**
- `infrastructure.geo` — GoongMapService (routing, ETA, geocoding)
- **Redis GEO** — driver location tracking (GEOADD/GEORADIUS)
- **WebSocket** — real-time tracking + driver job offers

Chi tiết entity schema xem tại `04-domain-design/entities.md`.
