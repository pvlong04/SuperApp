# 01 — Tổng quan hệ thống SuperApp

> Đọc xong file này, bạn biết: **SuperApp là gì, gồm những gì, các thành phần kết nối ra sao, và lộ trình xây dựng**.

| Bạn sẽ hiểu | Map đến |
|---|---|
| Định nghĩa SuperApp, khác app thường ở đâu | `00-overview.md` §1–4 |
| 3 trụ + shared kernel | `02-use-cases/cross-domain.md` §10 |
| Bounded context và service map | `01-business-requirements.md` §3 |
| Actor và stakeholder | `01-business-requirements.md` §1 |
| NFR cốt lõi (SLA, latency, RPO) | `01-business-requirements.md` §4 |
| Roadmap 4 phase | `00-overview.md` §6 |

---

## 1. SuperApp là gì?

**SuperApp** là một ứng dụng duy nhất gói nhiều dịch vụ thường được người dùng dùng song song hằng ngày, sao cho **một tài khoản, một KYC, một ví, một loyalty** chạy chéo qua tất cả dịch vụ.

**Ví dụ thực tế:**

| App | Dịch vụ chính | Quốc gia |
|---|---|---|
| Grab | Ride + Food + Pay + Mart + Hotel + Insurance | Đông Nam Á |
| Gojek | Ride + Food + Pay + Mart + Send | Indonesia |
| WeChat | Chat + Pay + Mini-app + Marketplace | Trung Quốc |
| AliPay | Pay + Marketplace + Đầu tư + Bảo hiểm | Trung Quốc |
| MoMo | Pay + Bill + Investment + Marketplace nhỏ | Việt Nam (đang super hóa) |

**Vì sao không phải "3 app stacked"?**
Cài 3 app Shopee + Grab + MoMo riêng → user phải đăng ký 3 lần, có 3 ví, 3 loyalty, 3 lịch sử. SuperApp giải bài toán đó bằng **shared kernel** (xem §3).

---

## 2. Sản phẩm SuperApp này gồm những gì?

```mermaid
flowchart TB
    subgraph clients[Front-end clients]
        CA[Customer Mobile App]
        DA[Driver Mobile App]
        MA[Merchant Web/Mobile]
        AW[Admin Web]
    end

    GW[API Gateway / BFF]

    subgraph domains[Business Domains]
        MP[Marketplace<br/>Shopee-like]
        DL[Delivery<br/>Grab-like<br/>Food/Ride/Parcel]
        FT[FinTech / Wallet<br/>Kernel]
    end

    subgraph kernel[Shared Kernel]
        IAM[IAM &<br/>Auth]
        LOY[Loyalty]
        VOU[Voucher]
        NOT[Notification]
        CDP[CDP &<br/>Personalization]
    end

    subgraph data[Data Plane]
        PG[(Postgres)]
        RD[(Redis)]
        ES[(Elasticsearch)]
        CS[(Cassandra)]
        KF[Kafka<br/>Event Bus]
        DL2[(Data Lake)]
    end

    clients --> GW --> domains
    domains --> kernel
    domains --> data
    kernel --> data
```

**4 lớp:**

1. **Front-end clients** — 4 app khác nhau cho 4 đối tượng (Customer / Driver / Merchant / Admin), nhưng dùng chung backend.
2. **API Gateway** — cửa ngõ duy nhất từ ngoài vào: rate limit, auth check, route theo path.
3. **Business Domains** — 3 trụ nghiệp vụ.
4. **Shared Kernel** — chất keo giúp 3 trụ hoạt động như "một" sản phẩm.
5. **Data Plane** — kho dữ liệu, message bus, search index.

---

## 3. Vì sao shared kernel là quan trọng nhất?

Lấy ví dụ một flow chéo: **user tích điểm từ một bữa ăn → đổi sang voucher Marketplace → mua hàng → giao bằng Delivery → tip qua Wallet**:

```mermaid
sequenceDiagram
    actor U as Customer
    participant DL as Delivery (Food)
    participant LOY as Loyalty
    participant VOU as Voucher
    participant MP as Marketplace
    participant FT as Wallet

    U->>DL: Đặt food 200k
    DL->>FT: Trừ 200k từ Wallet
    DL->>LOY: Earn 200 point (event)
    U->>VOU: Đổi 200 point → voucher 30k MP
    U->>MP: Mua sản phẩm 150k + voucher 30k
    MP->>FT: Trừ 120k từ Wallet
    MP->>DL: Tạo đơn ship (Delivery domain)
    U->>FT: Tip shipper 10k
    FT-->>DL: Notify shipper
```

Trong một vòng tròn, **mỗi trụ phải gọi sang trụ khác**. Nếu kernel yếu (vd loyalty point không chuyển được giữa domain), trải nghiệm vỡ. Vì thế:

> **Nguyên tắc thiết kế:** Mọi quyết định ưu tiên phải hỏi *"cái này có làm shared kernel mạnh lên không?"* (xem `02-use-cases/cross-domain.md` §10).

---

## 4. Bounded Context Map

Mỗi *bounded context* (ranh giới ngữ nghĩa) tương ứng 1 hoặc vài microservice. Ranh giới được vẽ theo *ngôn ngữ chung của business* (DDD — Domain-Driven Design).

| Bounded Context | Service đại diện | Domain |
|---|---|---|
| Identity & Access | `iam-service` | Cross |
| KYC | `kyc-service` | Cross / FinTech |
| Wallet & Balance | `wallet-service` | FinTech |
| Ledger (Sổ kế toán) | `ledger-service` | FinTech |
| Payment Orchestration | `payment-service` | FinTech |
| Card Tokenization | `card-service` | FinTech |
| Bank Linking | `bank-link-service` | FinTech |
| Settlement | `settlement-service` | FinTech |
| Reconciliation | `reconciliation-service` | FinTech |
| Risk & Fraud | `risk-service` | FinTech / Cross |
| Catalog | `catalog-service` | Marketplace |
| Inventory | `inventory-service` | Marketplace |
| Cart | `cart-service` | Marketplace |
| Order (MP) | `order-mp-service` | Marketplace |
| Pricing (MP) | `pricing-mp-service` | Marketplace |
| Search | `search-service` | Marketplace |
| Review | `review-service` | Marketplace |
| Promotion | `promotion-service` | Marketplace |
| Recommendation | `recommendation-service` | Marketplace / Cross |
| Seller | `seller-service` | Marketplace |
| Driver | `driver-service` | Delivery |
| Restaurant | `restaurant-service` | Delivery |
| Trip / Order (DL) | `trip-service` | Delivery |
| Dispatch | `dispatch-service` | Delivery |
| Pricing / Fare | `pricing-fare-service` | Delivery |
| Geo & Routing | `geo-service` | Delivery |
| Location Stream | `location-stream-service` | Delivery |
| Tracking (Real-time) | `tracking-service` | Delivery |
| Loyalty | `loyalty-service` | Cross |
| Voucher | `promotion-x-service` | Cross |
| Notification | `notification-service` | Cross |
| Referral | `referral-service` | Cross |
| Support | `support-service` | Cross |
| CDP | `cdp-service` | Cross |
| Admin Console | `admin-console` (UI) | Cross |

Tổng cộng ~30 service ở phase đầy đủ. Phase 1 chỉ cần ~8 service.

---

## 5. Actors & Stakeholders

| Vai trò | Tương tác với hệ thống qua | Quan tâm chính |
|---|---|---|
| **Customer** | Customer Mobile App | Tiện lợi, an toàn tiền |
| **Seller** | Merchant Web/Mobile | Doanh thu, công cụ marketing, payout nhanh |
| **Driver** | Driver Mobile App | Thu nhập, tip, ưu đãi |
| **Restaurant** | Merchant Mobile | Đơn đều, payout T+1 |
| **Admin / Ops** | Admin Web | Vận hành driver pool, duyệt seller, dispute |
| **Compliance Officer** | Admin Web (Compliance Console) | KYC/AML, NHNN audit |
| **Risk Officer** | Admin Web (Risk Console) | Fraud, chargeback |
| **CS Agent** | Admin Web (Support Console) | Ticket, SLA |
| **Founder/Exec** | Dashboard | KPI tổng |
| **Bank / PSP Partner** | API tích hợp | Reconciliation, settlement |

---

## 6. Yêu cầu phi chức năng cốt lõi (NFR)

Tóm tắt từ `01-business-requirements.md` §4:

| Metric | Target | Áp dụng cho |
|---|---|---|
| API p99 latency (sync) | < 300 ms | Đa số API |
| Search p95 | < 150 ms | Marketplace search |
| Payment authorization | < 2s p95 | Checkout |
| Location update end-to-end | < 1s | Tracking |
| Wallet/Ledger uptime | 99.95% | FinTech kernel |
| Marketplace Order uptime | 99.9% | MP |
| Delivery Dispatch uptime | 99.9% | DL |
| RPO (Wallet) | ≤ 5 phút | Ledger |
| RTO | ≤ 1h | Critical services |
| Scale Year 2 | 5M MAU, 50K RPS, 10K concurrent rides | Tổng |

**Nguyên tắc bất di bất dịch (xem `00-overview.md` §7):**
1. Wallet-first
2. One identity (1 user, 1 KYC, 1 loyalty)
3. API-first
4. Mobile-first
5. Compliance by design
6. Observability is non-negotiable
7. Data flywheel
8. Idempotent everywhere

---

## 7. Roadmap 4 Phase (12 tháng)

```mermaid
gantt
    title SuperApp Year 1 Roadmap
    dateFormat YYYY-MM
    axisFormat %m

    section Phase 1 (Wallet)
    Wallet + Ledger MVP       :p1, 2026-05, 4M
    Internal user 1000        :milestone, after p1, 0d

    section Phase 2 (Marketplace)
    Marketplace MVP           :p2, after p1, 2M
    10 merchant pilot         :milestone, after p2, 0d

    section Phase 3 (Delivery)
    Delivery pilot 1 quận     :p3, after p2, 3M
    30 restaurant + 50 driver :milestone, after p3, 0d

    section Phase 4 (Scale)
    Scale + BNPL              :p4, after p3, 2M
    100K MAU, TPV 50tỷ        :milestone, after p4, 0d

    section Year-End
    Hardening + License       :p5, after p4, 1M
    200K MAU                  :milestone, after p5, 0d
```

| Phase | Mốc | KPI cứng |
|---|---|---|
| **1** | T4 | 1.000 internal user; Wallet 1K RPS; ledger zero diff 7 ngày liên tiếp; pass pentest L1 |
| **2** | T6 | 10 merchant pilot, 5K MAU, GMV 500tr/tháng; pass compliance review sàn TMĐT |
| **3** | T9 | 30 restaurant + 50 driver; 20K MAU; trip success > 95%, ETA accuracy ±3 phút |
| **4** | T11 | 100K MAU; Wallet TPV 50 tỷ/tháng; chargeback < 0.1%; pass NHNN inspection trial |
| **Year 1** | T12 | 200K MAU; doanh thu phí thanh toán > 0; có (hoặc đã ký) license trung gian thanh toán |

---

## 8. Bộ tài liệu dự án — đọc file nào để biết gì?

| Tôi đang tìm... | Mở file |
|---|---|
| Vision, "tại sao xây" | `00-overview.md` |
| Yêu cầu chức năng có ID `BR-*`, NFR, KPI | `01-business-requirements.md` |
| Flow chi tiết của 1 use case (vd checkout) | `02-use-cases/{marketplace,delivery,fintech,cross-domain}.md` |
| Khái niệm nghiệp vụ (mới học) | `learning/02..05-nghiep-vu-*.md` |
| Tech stack mô tả | `learning/06-cong-nghe-de-xuat.md` |
| Schema entity, ERD | `04-domain-design/entities.md` |
| Danh sách API endpoint | `06-api-design/api-catalog.md` |

---

## 9. Anti-patterns ở tầng tổng quan

> Đây là những sai lầm thiết kế tổng thể thường gặp khi xây SuperApp lần đầu.

- 🚧 **Coi SuperApp = "3 app stacked"** → Không có cross-sell, mỗi domain tự đẻ user/wallet/loyalty riêng → ăn ngân sách marketing 3 lần.
- 🚧 **Để Marketplace/Delivery quản lý ví riêng** thay vì FinTech kernel → ledger phân mảnh, không reconcile được.
- 🚧 **Không có Event Bus chung** → mỗi domain gọi REST sync sang domain khác → cascading failure khi 1 service xuống.
- 🚧 **Bounded context vẽ theo cấu trúc team** thay vì theo business → service quá to hoặc quá nhỏ, sửa 1 feature đụng 3 service.
- 🚧 **Compliance làm sau cùng** → tới khi xin license NHNN mới biết phải refactor ledger → trễ 6 tháng.
- 🚧 **Build cho 5M MAU ngay từ đầu** → tốn vô ích Year 1; thay vào đó: thiết kế đúng nguyên tắc, scale khi cần.

---

## 10. Checkpoint

Trả lời được 5 câu sau là đã hiểu file này:

1. SuperApp khác "3 app cài chung 1 máy" ở điểm cốt lõi nào?
2. Liệt kê 5 service thuộc shared kernel.
3. Vì sao Wallet là **kernel** mà không phải Marketplace?
4. Phase 1 yêu cầu KPI gì? Phase 3 yêu cầu KPI gì?
5. Vẽ lại sơ đồ Mermaid §2 từ trí nhớ trên giấy. (Bài tập)

**Bài tập mở rộng:** chọn 1 use case cross-trụ (vd "đổi point ăn sang voucher gọi xe") và liệt kê các service nào phải gọi nhau theo thứ tự nào.

---

## 11. Glossary mini (file này)

| Thuật ngữ | Nghĩa |
|---|---|
| Super App | Ứng dụng tích hợp nhiều dịch vụ chia sẻ chung kernel |
| Shared Kernel | Các dịch vụ dùng chung của mọi domain (IAM, Wallet, Loyalty,...) |
| Bounded Context | Ranh giới ngữ nghĩa của một phần nghiệp vụ (DDD) |
| Kernel | "Hạt nhân" — trong dự án này là FinTech/Wallet |
| BFF | Backend-For-Frontend — gateway riêng cho từng client |
| RPO | Recovery Point Objective — mất tối đa bao nhiêu dữ liệu khi sự cố |
| RTO | Recovery Time Objective — bao lâu để hồi phục |
| MAU / DAU | Monthly / Daily Active User |
| GMV | Gross Merchandise Value — tổng giá trị giao dịch |
| TPV | Total Payment Volume — tổng giá trị thanh toán qua ví |
| KPI cứng | Chỉ số phải đạt mới được sang phase tiếp theo |

---

➡️ **Tiếp theo:** [`06-cong-nghe-de-xuat.md`](./06-cong-nghe-de-xuat.md) — hiểu công nghệ trước khi đi vào nghiệp vụ.
