# 04 — Nghiệp vụ Delivery (Grab-like)

> Đọc xong file này, bạn hiểu: **food/ride/parcel khác nhau ra sao, geo-indexing là gì, dispatch chọn driver bằng điểm số nào, surge pricing hoạt động thế nào, và vì sao real-time tracking phải dùng WebSocket**.

| Bạn sẽ hiểu | Map đến |
|---|---|
| 3 sub-domain food/ride/parcel | `02-use-cases/delivery.md` §1 |
| Dispatch logic | UC-DL-22 ⭐ |
| Surge pricing | UC-DL-01 BR-DL-11 |
| Real-time tracking | UC-DL-05 |
| Driver onboarding | UC-DL-20 |

---

## 1. Delivery khác Marketplace ở đâu?

| Khía cạnh | Marketplace | Delivery |
|---|---|---|
| Tempo | Async (vài giờ → vài ngày) | **Real-time** (vài phút) |
| Supply | Tồn kho (đã có) | **Driver online thay đổi liên tục** |
| Matching | Khách chọn seller | **Hệ thống chọn driver tự động** |
| Pricing | Cố định | **Surge theo cung-cầu** |
| Tracking | Trạng thái rời rạc | **GPS liên tục** |
| Cart | Có (multi-item) | Food có, Ride/Parcel không |

→ Delivery là bài toán **kinh tế cung-cầu thời gian thực**. Nó không phải CRUD đơn giản.

---

## 2. Ba sub-domain

### 2.1 Food order

- Có **restaurant** (3 bên: customer ↔ restaurant ↔ driver).
- Có **giỏ** (chọn nhiều món của 1 restaurant).
- 2 pha: restaurant chuẩn bị (~15p) **rồi** driver giao.

### 2.2 Ride (gọi xe)

- 2 bên: customer ↔ driver.
- Không có giỏ, chỉ có pickup → drop.
- Loại xe: bike (1 khách), car4 (4 khách), car7 (7 khách).
- Pickup window 5 phút (driver tới rồi mà khách không thấy → no-show + phí).

### 2.3 Parcel (gửi đồ)

- Sender → recipient (có thể khác user).
- Có thể COD (recipient trả tiền cho driver, ta thu hộ).
- Khai báo trọng lượng + giá trị → tính phí.

---

## 3. Geo-indexing — quản lý vị trí

### 3.1 Lat/Lng cơ bản

Một điểm trên Trái Đất = `(latitude, longitude)`. VN ở khoảng `lat=8..23, lng=102..110`.

Khoảng cách 2 điểm tính bằng **Haversine formula** (đường tròn lớn). Với khoảng cách nhỏ (<10km), xấp xỉ **Euclid** đủ tốt.

### 3.2 Vì sao không query SQL `WHERE distance < x`?

```sql
SELECT * FROM drivers
WHERE haversine(lat, lng, ?, ?) < 3000
```

Sai vì:
- Full table scan, không dùng index.
- 10K driver online × mỗi customer request = O(N²).
- Latency 200ms cho 1 query đơn giản.

→ Cần **spatial index**.

### 3.3 Geohash vs H3

| Cách | Cấu trúc | Đặc tính |
|---|---|---|
| **Geohash** | Ô vuông, chia bậc | Khoảng cách 2 ô liền không đều |
| **H3 (Uber)** ⭐ | Lưới hexagon | Khoảng cách 2 ô láng giềng **đều nhau** — tốt cho dispatch |
| **PostGIS** | R-Tree | Mạnh, phức tạp, tốn tài nguyên |

**H3 cell** có 16 cấp (resolution 0..15). Res 8 ~ ô hình lục giác đường kính ~1km — phù hợp dispatch trong thành phố.

### 3.4 Redis GEO

Redis có lệnh built-in cho geo:

| Command | Mục đích |
|---|---|
| `GEOADD key lng lat member` | Thêm điểm |
| `GEOSEARCH key FROMLONLAT lng lat BYRADIUS 3 km ASC COUNT 10` | Tìm 10 điểm gần nhất < 3km |

→ Lookup 10 driver gần nhất: ~1ms.

**Trong dự án:**
- Mỗi zone có 1 key Redis: `driver:online:zone:HN_DongDa`.
- Driver online → `GEOADD`. Driver offline → `ZREM`.
- Dispatch query: `GEOSEARCH FROMLONLAT pickup_lng pickup_lat BYRADIUS 5 km COUNT 50`.

### 3.5 Khi nào cần PostGIS?

- Khi cần lưu **polygon zone** (vẽ ranh giới quận trên map).
- Khi cần query phức tạp ("driver nào trong polygon X **và** không thuộc polygon Y").
- Redis GEO chỉ làm radius search đơn giản — đủ Phase 1.

---

## 4. Driver Location Stream

10K driver online × cập nhật mỗi 5s = **2000 record/giây**. 50B record/năm.

→ Không lưu mọi sample vào Postgres (quá tải).

**Pipeline:**

```mermaid
flowchart LR
    A[Driver app] -->|HTTP batch every 5s| B[location-stream-service]
    B -->|publish| C[Kafka topic<br/>delivery.driver.location.v1]
    C --> D1[Dispatch consumer<br/>update Redis GEO]
    C --> D2[Tracking consumer<br/>WebSocket push customer]
    C --> D3[Storage consumer<br/>write Cassandra/Scylla]
    D3 -.->|TTL 30 ngày| E[(Hot store)]
    D3 -.->|archive| F[(S3 cold)]
```

**Partition strategy:** topic partition theo `driver_id` (hoặc zone_id) → cùng 1 driver luôn vào cùng partition → ordering đảm bảo.

**Compression:** sample gồm `lat, lng, speed, heading, ts` — chỉ ~40 bytes/sample. Mỗi giờ 1 driver = 720 sample = 30KB. Compress LZ4 còn ~30%.

---

## 5. Dispatch Algorithm — chọn driver cho 1 đơn ⭐

Đây là **trái tim** của Delivery. Sai = mất khách (chờ lâu) hoặc mất driver (không đủ đơn).

### 5.1 Mục tiêu

Tối ưu đa mục tiêu:
1. ETA tới pickup nhanh.
2. Tỉ lệ accept cao (driver không reject).
3. Hoàn thành thành công.
4. Phân phối công bằng (không tập trung vào 1 driver).
5. Ưu tiên tier (Gold/Platinum).

### 5.2 Scoring formula

```
score = w1 × (1 / distance_to_pickup)      -- gần hơn = điểm cao
      + w2 × driver_rating                  -- rating tốt
      + w3 × acceptance_rate                -- ít từ chối
      + w4 × completion_rate                -- ít hủy giữa chừng
      + w5 × tier_match                     -- ưu tiên Gold đơn cao cấp
      - w6 × recent_assignment_load         -- không quá tải
```

**Trọng số w1..w6 cấu hình động** (admin chỉnh được mà không deploy). Vd ngày mưa tăng `w1` (gần ưu tiên hơn rating).

### 5.3 Flow dispatch

```mermaid
sequenceDiagram
    actor U as Customer
    participant TRIP as trip-service
    participant DIS as dispatch-service
    participant REDIS as Redis GEO
    participant DRV as Driver

    U->>TRIP: Đặt food order
    TRIP->>DIS: Dispatch(orderId, pickup_loc, type)
    DIS->>REDIS: GEOSEARCH 5km, COUNT 50
    REDIS-->>DIS: 50 candidate
    DIS->>DIS: Score & sort top-5
    
    loop Mỗi candidate (TTL 12s)
        DIS->>DRV: Offer (push WebSocket)
        alt Accept trong 12s
            DRV->>DIS: ACCEPT
            DIS->>TRIP: Assigned(driverId)
            TRIP->>U: notify "Driver A đã nhận"
        else Reject hoặc timeout
            DRV-->>DIS: REJECT
            note over DIS: thử candidate kế tiếp
        end
    end
    
    alt Hết 5 candidate
        DIS->>REDIS: GEOSEARCH 10km (mở rộng)
        DIS->>DIS: Lặp tối đa 3 vòng
    end
    
    alt Sau 3 vòng vẫn fail
        DIS->>TRIP: NO_DRIVER_FOUND
        TRIP->>U: notify "Không tìm được, hoàn tiền + voucher xin lỗi"
    end
```

### 5.4 NFR mục tiêu

- p99 thời gian từ "đặt đơn" → "có driver accept": **< 30s**.
- p95 ride pickup ETA: **< 5 phút** (đô thị).
- Acceptance rate driver tier Gold: **> 75%**.

---

## 6. Surge Pricing — giá theo cung-cầu

Khi cầu vượt cung trong 1 zone → tăng giá để:
1. Hạ cầu (1 số user thấy đắt → đợi sau).
2. Tăng cung (driver thấy thu nhập cao → online thêm).

### 6.1 Công thức cơ bản

```
demand = số request trong 5 phút gần nhất ở zone
supply = số driver online + idle trong zone

ratio = demand / supply

surge = clamp(ratio / target_ratio, 1.0, 2.5)
```

`target_ratio` cấu hình (vd 1.2 — kỳ vọng 1.2 đơn / driver). `cap 2.5` để tránh giá phi mã làm user phẫn nộ.

**Update tần suất:** mỗi **30 giây** một lần per zone. Push xuống app qua event `delivery.surge.changed.v1` để app cập nhật quote hiển thị.

### 6.2 Transparency

User phải thấy **rõ ràng** surge × bao nhiêu lần. Vd "Giá hiện đang x1.5 do nhu cầu cao". Nếu giấu → mất niềm tin.

---

## 7. Real-time Tracking

Customer đặt đơn → muốn xem driver đang ở đâu mỗi 5s trên bản đồ.

### 7.1 WebSocket vs SSE vs Long-poll

| Cách | Direction | Khi dùng |
|---|---|---|
| **Long-polling** | C ← S (mỗi 5s gửi request) | Tệ nhất, đừng dùng |
| **SSE** | S → C (1 chiều) | Push event đơn giản — OK |
| **WebSocket** ⭐ | 2 chiều | Tracking + chat customer ↔ driver |

### 7.2 Kiến trúc Tracking

```mermaid
flowchart LR
    DRV[Driver app] -->|push location| LS[location-stream-service]
    LS -->|publish| K[Kafka<br/>delivery.driver.location.v1]
    K --> TRK[tracking-service<br/>WebSocket]
    TRK -->|push| CUS[Customer app]
```

**Scaling WebSocket:**
- Mỗi customer connect đến **1 instance** tracking-service.
- Khi message tới Kafka, instance nào "owns" connection của customer đó mới push.
- Cách thường: dùng Redis Pub/Sub làm bus — mỗi instance subscribe channel `track:trip:<tripId>`. Khi nhận, push qua WS.

**Sticky session:** Load balancer (NLB / Istio) phải đảm bảo client luôn route về **cùng** instance trong suốt connection (vì WS stateful).

### 7.3 ETA update

Mỗi 30s recompute ETA từ driver location → push xuống. ETA tính bằng routing engine (`geo-service` adapter Google/Mapbox).

---

## 8. Driver Onboarding & Compliance

Driver không phải user thường — họ chở khách, có rủi ro pháp lý.

**Yêu cầu:**
1. KYC L2 user gốc.
2. GPLX còn hiệu lực (OCR + lookup hệ thống).
3. Đăng ký xe (cavet xe).
4. Bảo hiểm xe (trách nhiệm dân sự).
5. Background check (qua đối tác — nếu chở khách).
6. Training online + quiz (kiến thức luật + dịch vụ khách hàng).
7. Admin duyệt cuối cùng.

**SLA vi phạm:**
- 3 lần / tháng → cảnh báo.
- 6 lần / tháng → suspend (chờ retrain).
- Hành vi nghiêm trọng (sàm sỡ khách) → ban vĩnh viễn + báo công an.

---

## 9. State Machine — Food Order vs Ride

### 9.1 Food order

```mermaid
stateDiagram-v2
    [*] --> WAITING_RESTAURANT
    WAITING_RESTAURANT --> CANCELLED: restaurant không accept 60s
    WAITING_RESTAURANT --> PREPARING: accept
    PREPARING --> READY
    READY --> IN_TRANSIT: driver picked
    IN_TRANSIT --> COMPLETED: delivered
    PREPARING --> CANCELLED: out-of-stock món
    [*] --> CANCELLED
```

### 9.2 Ride trip

```mermaid
stateDiagram-v2
    [*] --> REQUESTED
    REQUESTED --> DRIVER_ASSIGNED: dispatch accept
    REQUESTED --> NO_DRIVER: dispatch fail 3 vòng
    DRIVER_ASSIGNED --> DRIVER_ARRIVING
    DRIVER_ARRIVING --> WAITING_CUSTOMER: tới pickup
    WAITING_CUSTOMER --> ON_TRIP: khách lên
    WAITING_CUSTOMER --> CANCELLED: no-show 5 phút (phí 50%)
    ON_TRIP --> COMPLETED: drop-off
    ON_TRIP --> CANCELLED: customer hủy giữa đường (phí + km đã đi)
```

---

## 10. Cancellation Policy

| State | Customer hủy | Phí |
|---|---|---|
| WAITING_RESTAURANT / REQUESTED | OK | 0 |
| Restaurant ACCEPTED → PREPARING | OK | Phí món đã chuẩn bị |
| Driver assigned | OK | 0–15k phí dispatch (tùy zone) |
| Driver arriving | OK | 15k |
| No-show pickup (Ride) | — | 50% fare nếu KYC ≥ L1 |
| IN_TRANSIT (Food) | KHÔNG | — |
| ON_TRIP (Ride) | OK | Fare tới điểm hủy |

---

## 11. Anti-patterns

- 🚧 **Query driver location bằng SQL `WHERE distance < x`** — không scale, dùng Redis GEO / PostGIS.
- 🚧 **Dispatch chạy synchronous** (block customer chờ trong cùng request) — nếu dispatch chậm UI lag. Dùng async + push notify.
- 🚧 **Surge tính ở client** → user lừa được. Bắt buộc server.
- 🚧 **Lưu driver location vào Postgres bằng INSERT mỗi sample** → 2K writes/s = bóp chết DB. Dùng Cassandra/Scylla hoặc TimescaleDB.
- 🚧 **WebSocket không sticky session** → mỗi message client connect random instance, không nhận được message.
- 🚧 **Offer cho 1 driver, không TTL** → driver không phản hồi mà không có ai khác → user chờ vô tận.
- 🚧 **Cho driver online không KYC L2** → vi phạm pháp lý.
- 🚧 **Không log mọi state transition** của trip → khi dispute không tra được.
- 🚧 **Tính surge bằng số đơn pending** mà không trừ supply → phồng/xẹp không hợp lý.
- 🚧 **Chia partition Kafka driver location theo round-robin** → mất ordering của 1 driver.

---

## 12. Checkpoint

1. Vì sao Delivery không lưu mỗi sample location vào Postgres? Dùng gì thay thế?
2. Geohash và H3 khác gì? Vì sao Uber dùng H3?
3. Viết lại 5 factor của scoring formula dispatch (không cần thuộc trọng số).
4. Surge cap x2.5 — vì sao không cho cao hơn?
5. Sticky session là gì? Tại sao WebSocket cần?

**Mini-exercise:**
Tính surge multiplier theo công thức:
- `demand = 120 request / 5 phút trong zone Q1`
- `supply = 40 driver online + idle`
- `target_ratio = 1.5`
- Cap [1.0, 2.5]

Kết quả? Nếu admin tăng `target_ratio = 2.0`, surge giảm còn bao nhiêu?

---

## 13. Glossary

| Thuật ngữ | Nghĩa |
|---|---|
| Dispatch | Quy trình ghép đơn ↔ driver |
| Offer | Lời mời gửi driver chấp nhận đơn |
| Acceptance rate | Tỉ lệ accept của driver |
| Completion rate | Tỉ lệ hoàn tất sau accept |
| Surge | Hệ số nhân giá khi nhu cầu cao |
| ETA | Estimated Time of Arrival |
| Geo-index | Cấu trúc tìm kiếm không gian |
| Geohash | Mã hóa lat/lng thành chuỗi cho ô vuông |
| H3 | Lưới hexagon do Uber phát triển |
| PostGIS | Extension Postgres cho không gian |
| Pickup window | Thời gian driver chờ khách (5 phút) |
| No-show | Khách không xuất hiện → phí |
| Sticky session | LB luôn route 1 user về 1 instance |
| Pub/Sub | Pattern publisher/subscriber qua bus |
| Zone | Khu vực địa lý (quận/cluster) |
| Partition (Kafka) | Phân mảnh để parallel |

---

➡️ **Tiếp theo:** [`05-nghiep-vu-cross-cutting.md`](./05-nghiep-vu-cross-cutting.md) — Auth, Loyalty, Voucher, Notification.
