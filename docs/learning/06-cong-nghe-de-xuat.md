# 06 — Công nghệ đề xuất cho SuperApp

> Đọc xong file này, bạn biết: **mỗi thành phần nên dùng công nghệ gì, vì sao chọn nó, và khi nào nên đổi sang lựa chọn khác**. Không có code thực thi — chỉ khái niệm + lý do.

| Bạn sẽ hiểu | Map đến |
|---|---|
| Stack front-end / back-end / DB / messaging | `01-business-requirements.md` §4 (NFR) |
| Khi nào dùng tech nào (decision tree) | `02-use-cases/*` (loại workload) |
| PSP / eKYC / Map provider ở Việt Nam | `02-use-cases/fintech.md` §2 |
| Anti-pattern khi chọn tech | — |

---

## 1. Front-end

### 1.1 Mobile App (Customer + Driver)

| Lựa chọn | Ưu | Nhược | Khi nào chọn |
|---|---|---|---|
| **React Native** ⭐ | 1 codebase 2 platform, hot reload, hệ ecosystem JS lớn | Native bridge có overhead, một số animation phức tạp khó | Team nhỏ, budget hạn, cần ra 2 platform nhanh |
| **Flutter** | Performance tốt, UI consistent | Dart ít người, lib bên thứ 3 ít hơn JS | Team đã có kinh nghiệm Dart |
| **Native (Swift + Kotlin)** | Performance đỉnh, API mới nhất | Tốn nhân lực 2x | Khi tính năng yêu cầu native depth (AR, ML on-device) |

**Khuyến nghị dự án:** React Native (Year 1) → cân nhắc tách Native cho Driver app nếu cần GPS tracking deep ở Year 2.

### 1.2 Web (Admin + Merchant)

| Mục đích | Lựa chọn | Lý do |
|---|---|---|
| Admin Console | **Next.js + Tailwind** | SSR/SSG cho SEO không cần (internal), nhưng router tốt, DX nhanh |
| Merchant Portal | **Next.js + Tailwind** | Tái dùng component, có thể white-label cho seller lớn |
| Customer landing | Next.js | SEO + sharing OG image |

---

## 2. Back-end Framework

### 2.1 Framework chính

| Framework | Khi nào | Trong dự án này |
|---|---|---|
| **Java 17 + Spring Boot 3** ⭐ | Service transactional, đòi hỏi maturity (ledger, order, payment) | Default cho ~80% service |
| **Go (Gin/Fiber)** | Service real-time, throughput cao, latency thấp (dispatch, location-stream, tracking) | 2–3 service ở Delivery |
| **Node.js / TypeScript (NestJS)** | BFF, API Gateway custom, internal tools | API Gateway, một số BFF |
| **Python (FastAPI)** | ML inference, fraud scoring, ETL | Risk/ML service từ Phase 4 |

**Vì sao default Java + Spring Boot?**
- Hệ sinh thái fintech VN dùng nhiều → tuyển dụng dễ.
- Thư viện kế toán / ledger trưởng thành.
- Spring Cloud (Gateway, Sleuth, OpenFeign), Spring Authorization Server đầy đủ.
- JVM tuning có sẵn best practice cho high-throughput service.

**Tradeoff cần biết:** Java verbose, JVM ăn RAM hơn Go ~2x; cần config GC tuning cho service P0.

### 2.2 API Style — Khi nào dùng cái nào?

```mermaid
flowchart TD
    A[Cần gọi ai?] --> B{Bên ngoài hay nội bộ?}
    B -->|External client<br/>Mobile/Web| C[REST + JSON]
    B -->|Internal service-to-service| D{Cần performance?}
    D -->|Có| E[gRPC]
    D -->|Không| F[REST]
    A --> G{Real-time push?}
    G -->|Có| H[WebSocket / SSE]
    A --> I{Mobile cần aggregate nhiều?}
    I -->|Có| J[GraphQL BFF<br/>optional]
```

| Style | Khi dùng |
|---|---|
| **REST + JSON** | Mọi API external từ mobile/web. Dễ debug, dễ cache HTTP. |
| **gRPC** | Service-to-service hot path (vd `order-service` ↔ `wallet-service`). Schema bằng `.proto`. |
| **WebSocket** | Real-time tracking driver, in-app chat, dispatch offer. |
| **SSE (Server-Sent Events)** | One-way push (vd notification stream) — đơn giản hơn WS. |
| **GraphQL** | Optional, BFF cho mobile để gộp nhiều query thành 1 request. Không bắt buộc Year 1. |
| **Webhook** | Receive event từ PSP, bank, partner. |

---

## 3. Database

### 3.1 Tiêu chí chọn DB

| Workload | Đặc tính | Chọn |
|---|---|---|
| ACID transactional (tiền, đơn) | Strong consistency, multi-row TX | **Postgres** |
| Catalog (variant schema linh hoạt) | Schema-less, đọc nhiều, ghi vừa | **MongoDB** hoặc Postgres JSONB |
| Cart, session, idempotency key | TTL ngắn, read/write ms, key-value | **Redis** |
| Geo index (driver nearby) | Spatial query, low latency | **Redis GEO** (Phase 1) → **PostGIS** (scale) |
| Driver location (write nặng) | Time-series, ~5s/lần × 10K driver | **Cassandra/ScyllaDB** hoặc **TimescaleDB** |
| Full-text search | Inverted index, scoring, analyzer VN | **Elasticsearch** / OpenSearch |
| Analytics OLAP (report, dashboard) | Aggregation lớn, columnar | **ClickHouse** |
| Audit log immutable | Append-only, 10 năm | **Postgres partition** hoặc **S3 + Parquet** |

### 3.2 Bảng phân bổ — service nào dùng DB nào

| Service | Storage chính | Storage phụ |
|---|---|---|
| iam-service | Postgres | Redis (session) |
| kyc-service | Postgres | S3 (document) |
| wallet-service | Postgres | Redis (rate limit) |
| ledger-service | Postgres (partition theo tháng) | S3 (cold archive) |
| payment-service | Postgres | Redis (idempotency) |
| catalog-service | MongoDB | Elasticsearch (search) |
| inventory-service | Postgres | Redis (reservation TTL) |
| cart-service | Redis | — |
| order-mp-service | Postgres | Kafka (event) |
| search-service | Elasticsearch | — |
| driver-service | Postgres | Redis (status) |
| restaurant-service | Postgres | Redis (menu cache) |
| trip-service | Postgres | Redis (active trip) |
| dispatch-service | Redis (GEO + queue) | Kafka |
| location-stream-service | Cassandra/Scylla | Kafka |
| tracking-service | Redis (pub/sub) | — |
| loyalty-service | Postgres | Redis (balance) |
| voucher-service | Postgres | Redis (quota INCR) |
| notification-service | Postgres (history) | Redis (queue) |
| recommendation-service | ClickHouse / Feature Store | — |
| support-service | Postgres | Elasticsearch (chat search) |

### 3.3 Nguyên tắc DB

- ✅ **Mỗi service một database (logical)** — không chia chung DB. Nếu cần dữ liệu cross, gọi API hoặc subscribe event.
- ✅ **Postgres mặc định cho transactional** — chỉ đổi sang DB khác khi có lý do rõ ràng.
- ✅ **Redis không phải DB chính** — luôn coi là cache có thể mất.
- ✅ **Backup hàng ngày, retention 90 ngày**; ledger archive 10 năm (luật).

---

## 4. Messaging / Event Bus

### 4.1 Lựa chọn

| Tech | Pattern | Khi dùng | Trong dự án |
|---|---|---|---|
| **Kafka** ⭐ | Event streaming, log-compaction | Event chéo domain, high-throughput | Backbone chính |
| **RabbitMQ** | Queue, work distribution | Job queue đơn giản (gửi email, render PDF) | Optional |
| **AWS SQS** | Managed queue | Khi đã trên AWS, không muốn ops Kafka | Có thể dùng |
| **Redis Pub/Sub** | Fire-and-forget | Real-time notification trong cluster | Tracking |

### 4.2 Kafka — khái niệm cần nắm

- **Topic** — kênh sự kiện (vd `marketplace.order.placed`)
- **Partition** — chia topic thành mảng nhỏ để parallel; key quyết định partition.
- **Consumer Group** — nhóm consumer chia tải; mỗi message tới 1 consumer trong group.
- **Offset** — vị trí đọc; consumer commit offset để không re-process.
- **Exactly-once** — cần idempotent producer + transactional consumer.

### 4.3 Topic naming convention (cho dự án)

```
<domain>.<aggregate>.<event>
fintech.wallet.debited
marketplace.order.placed
delivery.driver.location
super.activity.v1
```

> Xem `02-use-cases/cross-domain.md` §8 cho schema chuẩn `super.activity.v1`.

---

## 5. Container, Orchestration, Mesh

### 5.1 Container & Orchestration

| Cấp | Tech | Khi cần |
|---|---|---|
| Container | **Docker** | Ngày đầu |
| Orchestrator | **Kubernetes (EKS / GKE)** | Khi > 5 service hoặc cần auto-scale |
| Package | **Helm** | Đóng gói deployment template |
| Deploy | **ArgoCD / FluxCD** (GitOps) | Khi > 10 service |

### 5.2 Service Mesh

| Tech | Khi đáng dùng |
|---|---|
| **Istio** ⭐ | ~20 service, cần mTLS toàn cluster, retry/timeout cấu hình ngoài code |
| **Linkerd** | Nhẹ hơn Istio, dễ ops, phù hợp nếu chưa cần feature đầy đủ |
| Không service mesh | Phase 1 với < 10 service — quá tải tài nguyên |

### 5.3 API Gateway

| Tech | Khi nào |
|---|---|
| **Spring Cloud Gateway** | Đồng nhất stack Java/Spring; route, filter dễ |
| **Kong** | Plugin-rich, cộng đồng lớn |
| **Envoy (qua Istio)** | Khi đã có mesh |
| **AWS API Gateway** | Cloud-native, ít ops, nhưng vendor lock-in |

---

## 6. Observability (3 trụ)

> Không có log/metric/trace → không deploy. (Nguyên tắc từ `00-overview.md` §7).

| Trụ | Stack đề xuất |
|---|---|
| **Metrics** | Prometheus + Grafana |
| **Logs** | Loki (đơn giản) hoặc ELK (Elasticsearch + Kibana) |
| **Traces** | OpenTelemetry SDK → Tempo hoặc Jaeger |
| **Alerting** | Alertmanager + PagerDuty/Opsgenie |
| **RUM (front-end)** | Sentry hoặc Datadog RUM |

**Mọi service phải có (checklist khi tạo service mới):**
- Dashboard Grafana riêng
- Alert P0 / P1 đầy đủ
- Runbook khi alert (ghi cách xử lý)
- SLO định nghĩa rõ

---

## 7. Security & Secret

| Mục | Tech | Ghi chú |
|---|---|---|
| Secret store | **HashiCorp Vault** hoặc **AWS Secrets Manager** | KHÔNG bao giờ commit secret vào git |
| TLS | Let's Encrypt + ACM | TLS 1.3 cho mọi external traffic |
| mTLS internal | Istio | Auto-rotate cert |
| WAF | Cloudflare hoặc AWS WAF | Block OWASP top 10 |
| DDoS | Cloudflare | Rate limit cấp edge |
| Card token | Đối tác PCI DSS Level 1 (vd VNPay) | KHÔNG bao giờ lưu PAN raw |
| PII encryption | AES-256 at-rest | Postgres TDE hoặc column-level |

---

## 8. CI/CD

| Stage | Tech | Note |
|---|---|---|
| Source | GitHub / GitLab | Mono-repo (Nx/Turborepo) hoặc multi-repo |
| CI | **GitHub Actions** hoặc GitLab CI | Build, test, security scan, image build |
| Image registry | ECR / GCR / Harbor | Vulnerability scan (Trivy) |
| CD | **ArgoCD** | GitOps, declarative |
| Quality gate | SonarQube + Snyk | Block PR nếu fail |

**Pipeline mẫu:**
```mermaid
flowchart LR
    A[PR created] --> B[Lint + Unit test]
    B --> C[Build image]
    C --> D[Security scan]
    D --> E[Deploy preview env]
    E --> F[E2E test]
    F --> G[Merge → main]
    G --> H[Deploy staging]
    H --> I[Manual gate]
    I --> J[Deploy prod canary 10%]
    J --> K[Monitor metrics 30min]
    K --> L[Promote 100%]
```

---

## 9. Cloud & Hạ tầng

| Mục | Lựa chọn | Lý do |
|---|---|---|
| Cloud chính | **AWS Singapore** | Hệ sinh thái đầy đủ, gần VN |
| DC nội địa | **Partner local DC (Viettel/CMC/FPT)** | NĐ 53/2022 — dữ liệu cá nhân phải lưu tại VN |
| CDN | **Cloudflare** + AWS CloudFront | Image, static asset |
| Object storage | **S3** | Hình sản phẩm, document KYC |
| DNS | Route53 / Cloudflare | — |
| Backup off-site | S3 cross-region | RPO/RTO |

**Lưu ý quan trọng:** Dữ liệu PII (CCCD, KYC document) **phải** lưu trong VN. Backup có thể cross-region nhưng bản chính tại VN.

---

## 10. Tích hợp bên thứ ba (VN-specific)

### 10.1 Payment Service Provider (PSP)

| Provider | Vai trò | Phase |
|---|---|---|
| **VNPay** | Cổng thanh toán thẻ ATM nội địa + Visa/Master + QR | Phase 1 |
| **Napas (NaPas Bank Connect)** | Bank transfer, VietQR | Phase 1 |
| **VietQR (Napas247)** | QR liên ngân hàng | Phase 1 |
| Ngân hàng đối tác (white-label) | License trung gian thanh toán trước khi tự xin | T1–T18 |
| Visa/Mastercard | Card scheme | Phase 1 |
| BIDV/Vietcombank/Techcombank | Bank Connect (Open Banking) | Phase 4 |

### 10.2 eKYC Provider

| Provider | Dịch vụ |
|---|---|
| **VNPT eKYC** | OCR CCCD, face matching, liveness |
| **FPT.AI** | Tương tự VNPT, giá cạnh tranh |
| **Trusting Social** | AML screening + credit score |

### 10.3 Map provider

| Provider | Pricing | Khi dùng |
|---|---|---|
| **Google Maps** | Trả phí theo request | Default — chất lượng cao nhất ở VN |
| **Mapbox** | Rẻ hơn Google ~30% | Khi traffic lớn |
| **OSRM (self-host)** | Free | Routing only, không có business POI |

### 10.4 Notification

| Channel | Provider |
|---|---|
| Push Android | FCM (Firebase) |
| Push iOS | APNs |
| Aggregator | OneSignal hoặc Airship |
| SMS | Mobifone/Viettel SMS Brand, hoặc Twilio (giá đắt hơn) |
| Email | SendGrid / AWS SES |
| Zalo OA | Zalo Notification Service (ZNS) |

---

## 11. Bảng tổng — Service × Tech (matrix nhanh)

| Service | Lang | API | DB | Cache | Event | Notes |
|---|---|---|---|---|---|---|
| iam-service | Java | REST + gRPC | Postgres | Redis | Kafka | OIDC |
| wallet-service | Java | REST + gRPC | Postgres | Redis | Kafka | ACID critical |
| ledger-service | Java | gRPC (internal) | Postgres | — | Kafka | Append-only |
| payment-service | Java | REST + gRPC | Postgres | Redis (idempotency) | Kafka | Saga orchestrator |
| catalog-service | Java | REST | MongoDB | Redis | Kafka | + ES sync |
| inventory-service | Java | gRPC | Postgres | Redis (reservation) | Kafka | TTL critical |
| cart-service | Java | REST | Redis | — | — | Stateful |
| order-mp-service | Java | REST + gRPC | Postgres | — | Kafka | Saga |
| search-service | Java | REST | Elasticsearch | — | — | — |
| dispatch-service | **Go** | gRPC | Redis (GEO + queue) | — | Kafka | Real-time, latency critical |
| location-stream-service | **Go** | gRPC | Cassandra | — | Kafka | High throughput |
| tracking-service | **Go / Node** | WebSocket | Redis (pub/sub) | — | — | Stateful WS |
| trip-service | Java | REST + gRPC | Postgres | Redis | Kafka | Saga |
| pricing-fare-service | Java | gRPC | Postgres | Redis | — | Surge calc |
| restaurant-service | Java | REST | Postgres | Redis | Kafka | — |
| driver-service | Java | REST + gRPC | Postgres | Redis (status) | Kafka | — |
| loyalty-service | Java | REST + gRPC | Postgres | Redis | Kafka | Mini-ledger |
| voucher-service | Java | REST + gRPC | Postgres | Redis (INCR quota) | Kafka | Race-safe |
| notification-service | Java | gRPC | Postgres | Redis (queue) | Kafka | Adapter pattern |
| risk-service | **Python** | gRPC | Postgres | Redis | Kafka | ML scoring |
| cdp-service | Java | REST | Postgres + ClickHouse | — | Kafka | — |
| support-service | Java | REST + WebSocket | Postgres + Elasticsearch | Redis | Kafka | Chat |
| reconciliation-service | Java | (batch) | Postgres + S3 | — | — | T+1 job |
| settlement-service | Java | (batch) | Postgres | — | Kafka | T+1 payout |

---

## 12. Quy mô đội ngũ đề xuất (cho tham khảo)

| Phase | Backend | Mobile | Web | DevOps | QA | Data/ML | Tổng |
|---|---|---|---|---|---|---|---|
| Phase 1 (Wallet) | 4 | 2 | 1 | 1 | 1 | 0 | ~9 |
| Phase 2 (+MP) | 6 | 2 | 2 | 1 | 2 | 0 | ~13 |
| Phase 3 (+DL) | 9 | 3 (thêm Driver) | 2 | 2 | 3 | 1 | ~20 |
| Phase 4 (Scale) | 12 | 3 | 2 | 3 | 4 | 2 | ~26 |

---

## 13. Anti-patterns khi chọn tech

- 🚧 **Một DB Postgres chia chung mọi service** → mỗi schema change đụng nhiều team, không scale được riêng.
- 🚧 **Dùng Kafka làm RPC** (producer block chờ consumer reply) → Kafka không phải để gọi đồng bộ; dùng gRPC/REST.
- 🚧 **Vendor lock-in sớm** (vd build hết trên AWS Lambda) → khó move khi giá hoặc luật thay đổi. Phase 1 ưu tiên portable.
- 🚧 **Lựa tech mới nhất "vì sexy"** (vd dùng database alpha cho ledger) → bug, không tuyển được người.
- 🚧 **Không có observability từ đầu** → khi prod fail không biết tại sao; phải retro-fit metric/log/trace mất 2 tháng.
- 🚧 **Tự build payment gateway** → vi phạm PCI DSS, license. Luôn qua PSP.
- 🚧 **Build microservice ngay khi 3 dev** → ops overhead lớn hơn lợi ích. Bắt đầu modular monolith, tách dần.
- 🚧 **Bỏ qua schema migration tool** (Flyway/Liquibase) → drift schema giữa dev/staging/prod.

---

## 14. Checkpoint

1. Vì sao Postgres dùng cho ledger mà MongoDB dùng cho catalog?
2. Khi nào nên đổi từ Redis GEO sang PostGIS cho geo-index?
3. Khác biệt giữa gRPC và Kafka — khi nào dùng cái nào?
4. Service mesh giải quyết vấn đề gì? Phase nào mới đáng dùng?
5. Liệt kê 3 PSP/eKYC/Map provider VN.

**Bài tập:** Chọn 1 service trong bảng §11 và viết 1 đoạn 5–10 dòng giải thích lý do chọn stack đó (lang, DB, event, cache), KHÔNG copy lại bảng.

---

## 15. Glossary

| Thuật ngữ | Nghĩa |
|---|---|
| BFF | Backend-For-Frontend |
| ACID | Atomicity, Consistency, Isolation, Durability — đặc tính của transactional DB |
| GEO index | Cấu trúc dữ liệu cho query không gian (gần X) |
| PCI DSS | Payment Card Industry Data Security Standard |
| mTLS | Mutual TLS — 2 chiều xác thực bằng cert |
| Sticky session | Load balancer luôn route 1 user về 1 server (cho WebSocket) |
| GitOps | Quản lý infra qua git, deploy bằng tool đồng bộ với git |
| Canary | Triển khai % nhỏ trước, theo dõi, mới rollout 100% |
| Sidecar | Container phụ chạy cùng container chính (mesh, log shipper) |

---

➡️ **Tiếp theo:** [`02-nghiep-vu-fintech.md`](./02-nghiep-vu-fintech.md) — học nghiệp vụ kernel.
