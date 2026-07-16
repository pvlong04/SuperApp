# 03 — Nghiệp vụ Marketplace (Shopee-like)

> Đọc xong file này, bạn hiểu: **catalog/cart/order vận hành thế nào, vì sao split order theo seller, saga đặt hàng làm gì, return/refund chạy ra sao, và những "bẫy" thường gặp khi xây e-commerce**.

| Bạn sẽ hiểu | Map đến |
|---|---|
| Anatomy e-commerce | `02-use-cases/marketplace.md` |
| Order state machine | `02-use-cases/marketplace.md` §4 |
| Saga "Place Order" | UC-MP-05 ⭐ |
| Return / Refund | UC-MP-08 |
| Seller KYB | UC-MP-20 |

---

## 1. Marketplace gồm những gì?

Một sàn TMĐT C2C/B2C cơ bản chia làm 6 lớp nghiệp vụ:

```mermaid
flowchart LR
    A[Catalog<br/>SP + variant + giá] --> B[Cart<br/>Giỏ hàng]
    B --> C[Order<br/>Đặt hàng]
    C --> D[Payment<br/>Thanh toán]
    D --> E[Fulfillment<br/>Đóng gói + Giao]
    E --> F[Return<br/>Đổi/Trả]
    F --> D
```

Mỗi lớp có service riêng, có ngôn ngữ riêng, có sự cố riêng. Junior thường gộp tất cả vào "OrderService" — sai. Tách rõ giúp scale + thay đổi không xáo trộn.

---

## 2. Catalog — Product / Variant / SKU

Một sản phẩm thường có nhiều biến thể (variant). Ví dụ áo thun có 3 màu × 4 size = 12 variant. Mỗi variant là **1 SKU** riêng.

| Khái niệm | Ví dụ |
|---|---|
| **Product** | "Áo thun cotton X" — chung mô tả, hình ảnh, brand |
| **Variant** (SKU) | "Áo X — đen — size M" — có giá, tồn kho, mã vạch riêng |
| **Attribute** | `color: black`, `size: M` — dùng để filter |
| **Category** | "Thời trang nam > Áo thun" — cây danh mục |
| **Brand** | "Uniqlo" |

### 2.1 Schema attribute — EAV vs JSONB?

Junior thường gặp câu hỏi: "Khi attribute mỗi danh mục mỗi khác (laptop có RAM/SSD, áo có size/color), lưu sao?"

| Cách | Cách lưu | Ưu | Nhược |
|---|---|---|---|
| **EAV** (Entity-Attribute-Value) | Bảng `attribute_values(product_id, attr_key, value)` | Schema linh hoạt | JOIN nhiều, query khó |
| **JSONB** ⭐ | Cột `attributes JSONB` trong `products` | Đơn giản, Postgres index GIN | Khó constraint cross-attribute |
| **MongoDB** ⭐ | Schema-less native | Linh hoạt nhất | Không ACID liên service |

**Dự án này:** JSONB trong Postgres (nếu chọn Postgres) hoặc MongoDB cho catalog-service.

### 2.2 Multi-warehouse inventory

Một seller có thể có nhiều kho. Cùng 1 SKU có thể tồn ở 2 kho khác nhau, mỗi kho khác location, ship phí khác.

**Bảng `inventories` PK kép:** `(variant_id, warehouse_id)` với `on_hand`, `reserved`, `available = on_hand - reserved`.

**Khi customer đặt 2 áo và có 2 kho cùng có hàng:** ưu tiên kho gần địa chỉ giao nhất (giảm phí ship + ETA).

---

## 3. Cart đa-seller

Một giỏ có thể chứa hàng từ nhiều seller. Trên UI gom theo seller, mỗi seller có ô voucher riêng.

> **Quy tắc quan trọng:** 1 giỏ → checkout → có thể tạo **N order** (1 order / seller). Mỗi order tự fulfill, tự ship.

**Vì sao tách?**
- Mỗi seller có lịch fulfill riêng.
- Refund theo seller — nếu 1 seller giao sai, không ảnh hưởng seller khác.
- Settle T+1 theo seller, không thể trộn.

**Cart sống ở Redis** (hot path, đọc/ghi nhiều) — nếu user logout, persist sang Postgres.

---

## 4. Order State Machine

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> PENDING_CONFIRM: checkout
    PENDING_CONFIRM --> CONFIRMED: seller confirm
    PENDING_CONFIRM --> CANCELLED: auto 24h hoặc user/seller hủy
    CONFIRMED --> PACKED: seller đóng gói
    CONFIRMED --> CANCELLED: customer hủy (mất reliability)
    PACKED --> PICKED_UP: shipper lấy
    PACKED --> CANCELLED: seller hủy (vd hết hàng)
    PICKED_UP --> IN_TRANSIT
    IN_TRANSIT --> DELIVERED
    DELIVERED --> COMPLETED: 3 ngày không khiếu nại
    DELIVERED --> RETURN_IN_PROGRESS: customer return
    RETURN_IN_PROGRESS --> REFUNDED
    COMPLETED --> [*]
    REFUNDED --> [*]
    CANCELLED --> [*]
```

| State | Ai có thể chuyển tới? |
|---|---|
| `PENDING_CONFIRM` | System (sau khi payment authorized) |
| `CONFIRMED` | Seller |
| `PACKED` | Seller |
| `PICKED_UP` | Driver (Delivery domain) |
| `IN_TRANSIT` | Driver |
| `DELIVERED` | Driver |
| `COMPLETED` | System (auto sau 3 ngày) |
| `CANCELLED` | User / Seller / System (timeout) |
| `RETURN_IN_PROGRESS` | System (khi return approved) |
| `REFUNDED` | System (sau khi hàng về kho seller) |

**Vì sao state machine?** Tránh transition lung tung. Vd: `PICKED_UP → CANCELLED` bị disallow (đã pickup thì phải qua return).

---

## 5. Place Order — Saga 5 bước ⭐

Đặt hàng phải làm **nhiều việc nguyên tử** xuyên nhiều service: reserve inventory, quote pricing, authorize payment, create order, publish event.

**Vấn đề:** không thể bọc TX SQL xuyên service (2PC chết về performance, lock dài). Giải pháp: **Saga**.

### 5.1 Saga là gì?

Saga = chuỗi local transaction + bước **bù trừ (compensation)** nếu fail giữa chừng.

2 kiểu saga:
- **Orchestration**: có 1 service điều phối (orchestrator) gọi từng bước.
- **Choreography**: mỗi service tự lắng nghe event và phản ứng.

**Dự án này dùng Orchestration** cho "Place Order" — vì có nhiều nhánh fail tinh tế, dễ debug khi tập trung.

### 5.2 Flow Saga "Place Order"

```mermaid
sequenceDiagram
    actor U as Customer
    participant API as API Gateway
    participant ORD as order-mp-service<br/>(Saga Orchestrator)
    participant INV as inventory-service
    participant PRC as pricing-mp-service
    participant PAY as payment-service
    participant K as Kafka

    U->>API: POST /orders + Idempotency-Key
    API->>ORD: forward
    ORD->>ORD: Check idempotency (Redis)
    
    Note over ORD,INV: Step 1: Reserve inventory
    ORD->>INV: Reserve(variantIds, ttl=15min)
    INV-->>ORD: reservation_ids OR insufficient
    
    Note over ORD,PRC: Step 2: Final quote
    ORD->>PRC: FinalQuote(items, voucher, address)
    PRC-->>ORD: total + breakdown
    
    Note over ORD,PAY: Step 3: Authorize payment
    ORD->>PAY: Authorize(intent, amount)
    PAY-->>ORD: AUTHORIZED OR DECLINED
    
    Note over ORD: Step 4: Create order
    ORD->>ORD: INSERT orders + order_items
    
    Note over ORD,K: Step 5: Publish event
    ORD->>K: marketplace.order.placed.v1
    
    ORD-->>U: 201 Created
```

### 5.3 Compensation khi fail

| Bước fail | Hành động compensate |
|---|---|
| Step 1 (Inventory insufficient) | Return 422 — chưa làm gì, không cần compensate |
| Step 2 (Pricing fail) | Release reservation (TTL tự lo, hoặc explicit call) |
| Step 3 (Payment declined) | Release reservation + return 422 |
| Step 4 (DB INSERT fail) | Reverse payment authorization + release reservation |
| Step 5 (Kafka publish fail) | **NOT compensate** — order đã có trong DB, dùng outbox pattern để retry publish |

> **Outbox pattern:** Lưu event vào bảng `outbox_events` trong cùng transaction với order. Có 1 worker scan bảng đó publish lên Kafka, retry nếu lỗi → đảm bảo "exactly-once" mặc dù Kafka có thể down lúc đó.

### 5.4 Reserve inventory với TTL

**Vấn đề:** user click "Đặt hàng" → 15 phút sau mới chốt thanh toán (3DS slow). Trong 15 phút đó hàng không được đặt bởi người khác (oversell). Sau 15 phút nếu chưa pay → trả hàng lại pool.

**Cách:** mỗi `inventory_reservations` có `expires_at = now() + 15min`. Cron release hằng phút.

**Lưu ý race condition:**
- Nhiều user đặt cùng SKU cuối cùng → dùng `SELECT ... FOR UPDATE` (pessimistic lock) trên row inventory.
- Hoặc atomic UPDATE: `UPDATE inventories SET reserved = reserved + 1 WHERE variant_id=? AND warehouse_id=? AND on_hand - reserved >= 1` — kiểm tra điều kiện trong UPDATE.

---

## 6. Pricing engine — thứ tự apply

Tổng cuối phải tính theo **đúng thứ tự**, sai = tranh chấp với khách.

```
total = (Σ unit_price × qty)            -- subtotal
      + shipping_fee
      - voucher_discount                -- áp lên cái gì? xem bên dưới
      - loyalty_redeem
      + platform_fee
      + tax/VAT                         -- nếu áp dụng
```

### 6.1 Voucher apply lên đâu?

| Voucher type | Áp lên | Ví dụ |
|---|---|---|
| `FLAT` (giảm số tiền) | Subtotal | -30k với đơn ≥ 200k |
| `PERCENT` | Subtotal, có `max_discount` cap | 15% giảm, max 50k |
| `FREE_SHIP` | Shipping_fee | Miễn ship đến 30k |
| `CASHBACK` | KHÔNG giảm tại checkout, cộng vào ví **sau khi đơn DELIVERED** | 5% cashback |

> Câu hỏi cho junior: "VAT tính trước hay sau voucher?" Trong VN, voucher (chiết khấu thương mại) tính **trước** VAT khi tạo hóa đơn. Nhưng nội bộ ledger có thể track riêng để báo cáo thuế.

### 6.2 Voucher condition (DSL JSON)

```json
{
  "min_order": 200000,
  "first_time_in_domain": true,
  "applicable_sellers": ["uuid1", "uuid2"],
  "applicable_categories": ["fashion"],
  "time_of_day": { "from": "11:00", "to": "14:00" },
  "max_per_user_per_day": 1
}
```

Engine validate khi user áp dụng (`POST /vouchers/validate`) và **khóa quota atomic** (Redis INCR) tại bước `apply` trong saga.

---

## 7. Seller KYB & Payout

KYB = Know Your Business. Khác KYC cá nhân:

| Loại seller | Yêu cầu |
|---|---|
| Cá nhân | CCCD + tài khoản NH cá nhân; max 50tr/tháng |
| Hộ kinh doanh | + Giấy phép hộ kinh doanh |
| Doanh nghiệp | + GPKD + MST + tài khoản NH đứng tên công ty |

Seller có `seller_payout_config`:
- Bank link nhận payout
- Settlement frequency: T+1 / T+0 (phí) / T+7 (bonus)
- Reserve % cho merchant mới (default 5% trong 30 ngày)

---

## 8. Return / Refund

**Trigger window:** 7 ngày từ `DELIVERED`.

```mermaid
sequenceDiagram
    actor U as Customer
    participant API
    participant ORD as order-mp-service
    participant SEL as seller-service
    participant DL as Delivery (pickup)
    participant PAY as Payment

    U->>API: POST /orders/{id}/return-requests<br/>(lý do + ảnh/video)
    API->>ORD: create return_request PENDING_REVIEW
    ORD->>SEL: notify seller (48h to decide)
    
    alt Seller approve
        SEL->>ORD: APPROVED
        ORD->>DL: schedule pickup từ customer
        DL-->>ORD: PICKED_UP → IN_TRANSIT → RECEIVED (seller's kho)
        ORD->>PAY: trigger refund
        PAY->>U: notify "Refund 200k vào Wallet"
    else Seller reject
        SEL->>ORD: REJECTED + reason
        ORD->>U: notify "Bị từ chối — bạn có thể khiếu nại"
        U->>API: escalate Admin
        API->>ADMIN: dispute case
    end
```

**Refund routing:**

| User pay bằng | Refund về |
|---|---|
| Wallet | Wallet (instant, 1 ledger reverse) |
| Thẻ | Qua PSP (3–7 ngày) |
| COD | Wallet (vì user đã trả tiền mặt cho shipper, ta nợ user) |
| BNPL | Trả thẳng vào BNPL provider (Phase 4) |

**Rules:**
- Đồ tươi sống, đồ in theo yêu cầu, đồ dùng quá 7 ngày → không return.
- User > 3 yêu cầu return / tháng → flag risk.

---

## 9. Search & Recommendation

### 9.1 Search

Dùng **Elasticsearch** (hoặc OpenSearch — fork free của ES).

**Pipeline:**
- Product publish → `catalog-service` → Kafka event → `search-service` consume → index sang ES.
- Document chứa: title, description, category path, brand, attributes, price, popularity score, rating_avg.

**Analyzer tiếng Việt:**
- Tokenizer phân tách từ ghép Việt (`bàn ghế` → `bàn`, `ghế`).
- Lowercase, ascii folding (`bàn` → `ban`).
- N-gram (3-grams) cho auto-complete.

**Scoring:** mặc định TF-IDF/BM25 của ES + boost `popularity * 0.3 + rating * 0.2`.

### 9.2 Recommendation

Đơn giản nhất là **co-occurrence**: "khách mua A cũng mua B". Tính offline daily từ orders.

Phức tạp hơn (Phase 4): collaborative filtering matrix factorization, hoặc embedding (Word2Vec / Transformer).

---

## 10. Anti-patterns nghiệp vụ Marketplace

- 🚧 **1 order chứa nhiều seller** → khi 1 seller hủy 1 dòng phải đụng vào toàn order. Tách order theo seller ngay từ checkout.
- 🚧 **Không có TTL reserve** → tồn kho "ảo" mãi mãi. Bắt buộc TTL + cron release.
- 🚧 **Validate voucher ở client** → user sửa devtools = giảm 100%. Validate ở server, mỗi lần checkout phải re-validate.
- 🚧 **Tính `available = on_hand - reserved` ở app** → race. Để DB tính (generated column hoặc SELECT FOR UPDATE).
- 🚧 **Search bằng `WHERE title LIKE '%x%'`** → không scale, không phân tích tiếng Việt. Dùng Elasticsearch.
- 🚧 **Không snapshot giá lúc đặt** → seller tăng giá sau → khách thấy giá khác hóa đơn → khiếu nại.
- 🚧 **Refund qua PSP nhưng không reverse ledger** → recon T+1 lệch.
- 🚧 **Cho cancel sau khi `PICKED_UP`** → chuyển nhầm sang flow return.
- 🚧 **Saga không có compensation** → khi fail giữa chừng để lại data rác (reservation không release, payment authorized không capture).

---

## 11. Checkpoint

1. Vì sao mỗi seller phải 1 order riêng?
2. Saga "Place Order" có 5 bước — kể tên + bước nào cần compensate khi fail?
3. Voucher PERCENT 15% max 50k áp lên subtotal 500k → giảm bao nhiêu? Vì sao?
4. Reserve inventory với TTL 15 phút giải quyết vấn đề gì?
5. Khi customer pay bằng Wallet và return được approve → refund flow như thế nào (ledger entries)?

**Mini-exercise:**
Thiết kế schema bảng `inventories` cho multi-warehouse:
- 1 SKU có thể ở nhiều kho.
- Cần biết `on_hand`, `reserved`, `available` mỗi (SKU, kho).
- Khi đặt: muốn auto chọn kho gần địa chỉ giao.
- Khi 1 kho out-of-stock: phải fallback kho khác trong cùng order.

Viết schema bảng + 1 đoạn pseudo SQL cho "reserve 1 unit SKU X cho address Y" (chọn kho gần nhất còn hàng).

---

## 12. Glossary

| Thuật ngữ | Nghĩa |
|---|---|
| SKU | Stock Keeping Unit — mã variant để quản kho |
| Variant | Biến thể (màu, size) của product |
| Cart | Giỏ hàng |
| Checkout | Bước hoàn tất đặt |
| Place Order | Hành động tạo order |
| Saga | Chuỗi local TX + compensation |
| Orchestration | Có service điều phối |
| Choreography | Mỗi service tự phản ứng |
| Compensation | Bước hoàn tác khi fail |
| Outbox pattern | Bảng đệm event chờ publish |
| Reserve inventory | Giữ chỗ tồn kho tạm |
| Oversell | Bán quá số tồn |
| KYB | Know Your Business (cho seller) |
| Payout | Chuyển tiền cho seller |
| Settlement | Quy trình batch payout |
| Chargeback buffer | Reserve % để chống khiếu nại |
| Snapshot price | Khóa giá lúc đặt vào order_items |
| Fulfillment | Quá trình đóng gói + giao hàng |
| Dispute | Khiếu nại escalate Admin |
| Co-occurrence | Đo "thường mua chung" để gợi ý |

---

➡️ **Tiếp theo:** [`04-nghiep-vu-delivery.md`](./04-nghiep-vu-delivery.md) — Grab-like (real-time, dispatch).
