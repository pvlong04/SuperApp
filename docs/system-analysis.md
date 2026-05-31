# SuperApp — Phân Tích Chi Tiết Toàn Bộ Hệ Thống

> **Tài liệu phân tích tổng hợp** toàn bộ kiến trúc, nghiệp vụ, dữ liệu và API của SuperApp.
> Nguồn: `plan.md`, `plan-v2-2-1-final.md`, ERD overview, JPA entities, business requirements.

---

## 1. Tổng Quan Hệ Thống

### 1.1 Sứ Mệnh
Mang đến **một tài khoản số duy nhất** giúp người dùng Việt Nam **mua sắm, di chuyển, thanh toán và quản lý tài chính** trong cùng một ứng dụng.

### 1.2 Kiến Trúc
| Thành phần | Công nghệ | Mô tả |
|---|---|---|
| Backend | Spring Boot (Gradle Multi-Module) | 20 bounded-context modules + common |
| Frontend | React + Vite + TypeScript | SPA with Zustand state management |
| AI Service | Python FastAPI | Chatbot, Recommendation, Fraud, Image Search |
| Database | MySQL 8.0 | Primary datastore, Flyway migrations |
| Cache | Redis 7.0 | Session, cart, geo, flash sale stock, rate limit |
| Vector DB | Qdrant | Semantic search, product embeddings |
| Object Storage | MinIO (S3) | Avatar, product images, KYC docs, attachments |
| Reverse Proxy | Nginx | SSL termination, load balancing |
| Monitoring | Prometheus + Grafana | Metrics, dashboards, alerting |

### 1.3 Thống Kê Tổng
| Metric | Giá trị |
|---|---|
| Tổng module | 20 bounded contexts |
| Tổng entity | 106 (JPA + join tables) |
| Tổng API endpoint | 275 (270 HTTP + 5 WebSocket) |
| Cross-module references | 14 (logical + polymorphic) |
| Datastores | 4 (MySQL, Redis, Qdrant, MinIO) |
| Sprint plan | 36 sprints |

---

## 2. Kiến Trúc Module — 5 Domain Groups

### 2.1 🔵 Foundation (3 modules · 16 entities · 35 endpoints)

| Module | Entities | Endpoints | Chức năng |
|---|---|---|---|
| **identity** | 7 | 11 | Đăng ký, RBAC (users, roles, permissions), 2FA TOTP, OAuth Google |
| **session** | 4 | 9 | Login (password + OTP), refresh token, session management, logout |
| **user** | 5 | 15 | Profile, address book, KYC (3-tier), privacy settings, device tokens |

**Đặc điểm kiến trúc:**
- `users` là entity trung tâm, được tham chiếu logical từ **mọi module khác** qua `user_id`
- RBAC 4 role: USER, MERCHANT, DRIVER, ADMIN với permission-based access control
- Session module sở hữu login flow (tách khỏi identity từ v2.2.1)
- KYC 3 cấp: BASIC → VERIFIED → PREMIUM, ảnh hưởng wallet limits

### 2.2 🟢 Commerce (5 modules · 28 entities · 69 endpoints)

| Module | Entities | Endpoints | Chức năng |
|---|---|---|---|
| **catalog** | 10 | 26 | Category tree, shops, products, SKU variants, images, Q&A |
| **cart** | 3 | 9 | Cart per-user, saved-for-later, voucher preview |
| **order** | 6 | 15 | Order lifecycle (7 status), shipment tracking, invoice, tip |
| **returns** | 4 | 10 | Dispute thread, order returns, admin resolution |
| **review** | 5 | 9 | Star rating, images, shop reply, report, helpful vote |

**Đặc điểm kiến trúc:**
- SKU dùng `@Version` optimistic lock cho stock management
- Order items là **snapshot** (lưu product_name + unit_price tại thời điểm đặt)
- Cart write-through: Redis + MySQL đồng bộ
- `idempotency_key` trên orders chống duplicate khi retry

### 2.3 🟠 Finance (4 modules · 24 entities · 50 endpoints)

| Module | Entities | Endpoints | Chức năng |
|---|---|---|---|
| **payment** | 7 | 11 | Multi-gateway (VNPay, MoMo, ZaloPay, Wallet, COD), webhook, refund |
| **wallet** | 4 | 13 | Digital wallet, topup/withdraw/transfer, QR pay, bank accounts |
| **promotion** | 9 | 14 | Voucher engine, flash sale (Redis stock), loyalty points, banners |
| **merchant** | 4 | 12 | Merchant onboarding, payout T+1, shipping methods, bulk import |

**Đặc điểm kiến trúc:**
- Wallet dùng `@Version` optimistic lock cho balance updates
- Payment dùng **polymorphic ref** (`ref_type` + `ref_id`) phục vụ order/ride/food
- Flash sale stock quản lý qua Redis DECRBY atomic, rollback nếu payment timeout
- Webhook dedup qua `webhook_events.external_id` UNIQUE
- Merchant payout settlement T+1

### 2.4 🔴 Mobility (3 modules · 25 entities · 46 endpoints)

| Module | Entities | Endpoints | Chức năng |
|---|---|---|---|
| **driver** | 7 | 17 | Driver profile, vehicles, job dispatch, earnings, incentives, GPS |
| **ride** | 5 | 13 | Ride booking, multi-stop, GPS tracking, rating, parcel delivery |
| **food** | 13 | 16 | Restaurants, menus, options, food orders, group orders, promotions |

**Đặc điểm kiến trúc:**
- Driver jobs dùng **polymorphic ref** (`type` + `ref_id`) cho RIDE/FOOD/PARCEL
- Driver location: Redis GEOADD/GEOREM cho online status, REST fallback 30/min
- Ride: surge pricing dựa demand/supply, GPS tracking mỗi 5s
- Food: module lớn nhất (13 entities), hỗ trợ group order qua join_code
- WebSocket cho real-time tracking (rides, food orders, driver jobs)

### 2.5 🟣 Platform (5 modules · 13 entities · 75 endpoints)

| Module | Entities | Endpoints | Chức năng |
|---|---|---|---|
| **chat** | 5 | 10 | 1-1 chat, attachments, block, recall (2 min window) |
| **notification** | 3 | 8 | Multi-channel (Push/Email/SMS), preferences, DND schedule |
| **search** | 2 | 9 | FTS products/restaurants, autocomplete, trending, image search |
| **ai** | 6 | 13 | Chatbot (streaming SSE), recommendations, fraud detection |
| **admin** | 4 | 19 | Dashboard KPI, user management, moderation, audit logs, settings |

**Đặc điểm kiến trúc:**
- Chat realtime qua WebSocket STOMP
- Notification dùng event listener (ORDER/PAYMENT events)
- Search: MySQL ngram parser + Qdrant vector search + Redis autocomplete zset
- AI: Java→Python bridge qua FastAPI, fraud gọi nội bộ từ `/checkout/preview`
- Admin: read-only query layer trên Commerce + Finance modules

---

## 3. Data Architecture

### 3.1 Entity Distribution

| Domain | Modules | Entities | % |
|---|---|---|---|
| Foundation | identity, session, user | 16 | 15% |
| Commerce | catalog, cart, order, returns, review | 28 | 26% |
| Finance | payment, wallet, promotion, merchant | 24 | 23% |
| Mobility | driver, ride, food | 25 | 24% |
| Platform | chat, notification, search, ai, admin | 13 | 12% |
| **Total** | **20** | **106** | **100%** |

### 3.2 Cross-Module Reference Strategy

Các module giao tiếp qua 3 loại tham chiếu (KHÔNG dùng DB FK constraint cross-module):

| Loại | Mô tả | Ví dụ |
|---|---|---|
| **Logical Ref** | `bigint ref_id` validate ở application layer | `cart_items.sku_id` → `catalog.skus` |
| **Polymorphic Ref** | `varchar ref_type` + `bigint ref_id` | `payments.ref_type` = ORDER/RIDE/FOOD |
| **Snapshot Ref** | Copy data tại thời điểm tạo, không join | `order_items.product_name`, `unit_price` |

### 3.3 Key Design Patterns

| Pattern | Áp dụng tại | Lý do |
|---|---|---|
| **Optimistic Locking** | `skus.version`, `wallets.version` | Chống race condition concurrent updates |
| **Idempotency Key** | orders, rides, food_orders, parcels, payments | Chống duplicate khi network retry |
| **Soft Delete** | products, categories, reviews, promotions | Giữ historical data, phục hồi được |
| **Audit Trail** | BaseEntity (createdAt, updatedAt), audit_logs | Traceability cho compliance |
| **Event Sourcing (lite)** | order_history, wallet_transactions | Lịch sử state change, balance_after |
| **Double-Entry** | wallet_transactions (TRANSFER_IN/OUT) | Accounting integrity |

### 3.4 Storage Strategy

| Datastore | Dữ liệu | Pattern |
|---|---|---|
| **MySQL** | All entities, transactions, audit | Source of truth, ACID |
| **Redis** | Cart cache, driver geo, flash sale stock, session, rate limit, autocomplete | Write-through, TTL, atomic ops |
| **Qdrant** | Product embeddings, FAQ embeddings | Vector similarity search |
| **MinIO** | Images, documents, attachments | S3-compatible object storage |

---

## 4. API Architecture

### 4.1 API Statistics

| Module | HTTP | WS | Tổng | Auth Types |
|---|---|---|---|---|
| identity | 11 | - | 11 | PUBLIC, USER, ADMIN |
| session | 9 | - | 9 | PUBLIC, USER |
| user | 15 | - | 15 | USER, USER+OWN |
| catalog | 26 | - | 26 | PUBLIC, USER, MERCHANT+OWN, ADMIN |
| cart | 9 | - | 9 | USER, USER+OWN |
| order | 15 | - | 15 | USER, USER+OWN, MERCHANT+OWN |
| returns | 10 | - | 10 | USER+OWN, MERCHANT+OWN, ADMIN |
| merchant | 12 | - | 12 | USER, MERCHANT, MERCHANT+OWN |
| driver | 17 | 1 | 18 | USER, DRIVER, DRIVER+OWN |
| ride | 13 | 1 | 14 | USER, USER+OWN |
| food | 16 | 1 | 17 | PUBLIC, USER, USER+OWN |
| payment | 11 | - | 11 | USER, USER+OWN, ADMIN, WEBHOOK |
| wallet | 13 | - | 13 | USER |
| promotion | 14 | - | 14 | PUBLIC, USER, ADMIN |
| review | 9 | - | 9 | PUBLIC, USER+OWN, MERCHANT+OWN, ADMIN |
| chat | 10 | 1 | 11 | USER, USER+OWN |
| notification | 8 | 1 | 9 | USER, USER+OWN |
| search | 9 | - | 9 | PUBLIC, USER |
| ai | 13 | - | 13 | PUBLIC, USER, USER+OWN, ADMIN |
| admin | 19 | - | 19 | ADMIN |
| cross-cutting | 11 | - | 11 | WEBHOOK, USER, PUBLIC, ADMIN |
| **Total** | **270** | **5** | **275** | |

### 4.2 Authentication & Authorization

| Level | Mô tả | Mechanism |
|---|---|---|
| PUBLIC | Không cần token | Unrestricted |
| USER | JWT user bất kỳ role | `@PreAuthorize("isAuthenticated()")` |
| USER+OWN | JWT + owner check | `CustomPermissionEvaluator` (Redis cache 5') |
| MERCHANT | Role MERCHANT | `@PreAuthorize("hasRole('MERCHANT')")` |
| DRIVER | Role DRIVER | `@PreAuthorize("hasRole('DRIVER')")` |
| ADMIN | Role ADMIN | `@PreAuthorize("hasRole('ADMIN')")` |
| WEBHOOK | HMAC SHA512 + IP allowlist | Timing-safe verify, no JWT |

### 4.3 API Conventions

- **Base path**: `/api/v1` (trừ `/ws/v1/*` và `/actuator/*`)
- **Rate limit**: 100/min/IP anon, 500/min/user, 5/min sensitive, 30/min driver location
- **Idempotency**: POST side-effect cần header `Idempotency-Key: <uuid>` TTL 24h
- **Pagination**: Offset (`page/size/sort`) hoặc Cursor (`cursor/limit`)
- **Response**: `{ success, code, message, data, timestamp, traceId }`
- **WebSocket**: STOMP CONNECT với `Authorization: Bearer <jwt>`

---

## 5. Business Flows — Luồng Nghiệp Vụ Chính

### 5.1 Luồng Mua Hàng E-Commerce
```
User → Browse (catalog) → Add to Cart (cart) → Apply Voucher (promotion)
→ Checkout Preview (order+payment+fraud) → Place Order (order)
→ Payment (payment/wallet) → Merchant Confirm → Pack → Ship → Deliver
→ User Confirm → Review (review) → Merchant Payout (merchant+wallet)
```

**Modules tham gia:** catalog, cart, promotion, order, payment, wallet, notification, merchant, review
**Key patterns:** Idempotency key, stock snapshot, optimistic lock, event-driven notification

### 5.2 Luồng Đặt Đồ Ăn
```
User → Browse Restaurants (food) → Select Menu Items + Options
→ Group Order? (join_code) → Payment (payment)
→ Restaurant Accept → Prepare Food → Dispatch Driver (driver)
→ Driver Pickup → Delivery → Complete → Rate
```

**Modules tham gia:** food, payment, driver, notification, wallet
**Key patterns:** Polymorphic driver_jobs (type=FOOD), group order join_code, menu option values

### 5.3 Luồng Đặt Xe
```
User → Set Pickup/Destination → Add Stops? → Estimate Fare (surge)
→ Confirm Booking (idempotency) → Broadcast to Drivers (Redis GEO)
→ Driver Accept → En Route → Pickup → GPS Tracking (5s interval)
→ Drop Off → Payment → Rate Driver
```

**Modules tham gia:** ride, driver, payment, wallet, notification
**Key patterns:** Surge multiplier, GPS tracking (ride_locations), Redis GEOADD/GEOREM

### 5.4 Luồng Ví Điện Tử
```
Topup: User → Payment Gateway → Webhook → Credit Wallet (+balance_after)
Transfer: User → Scan QR/Enter ID → Verify → TRANSFER_OUT + TRANSFER_IN
Pay: User → Check Balance → Deduct → Create wallet_transaction
Withdraw: User → 2FA verify → Bank transfer → Debit wallet
```

**Modules tham gia:** wallet, payment, notification
**Key patterns:** @Version optimistic lock, double-entry transactions, QR token TTL 5', KYC tier limits

### 5.5 Luồng Flash Sale
```
Admin → Create Promotion + Flash Sale + Items (MySQL + Redis stock)
User → View Flash Sale → Attempt Purchase → Redis DECRBY (atomic)
→ Stock OK? → Create Order → Payment (15 min timeout)
→ Payment OK? → Confirm → Notify
→ Payment Fail? → Redis INCRBY (rollback) → Cancel
```

**Modules tham gia:** promotion, catalog, order, payment, notification
**Key patterns:** Redis atomic DECRBY, payment timeout rollback, dual write (Redis + MySQL)

---

## 6. Non-Functional Requirements

### 6.1 Performance SLOs
| Metric | Target |
|---|---|
| API p99 latency | < 300ms |
| Search p95 | < 150ms |
| Payment authorization | < 2s p95 |
| Location update | < 1s end-to-end |
| AI chatbot first token | < 800ms (SSE streaming) |

### 6.2 Availability SLOs
| Service | SLO |
|---|---|
| Wallet / Ledger / Payment | 99.95% |
| Marketplace / Order | 99.9% |
| Delivery dispatch | 99.9% |
| Search, Browse | 99.5% |
| Admin | 99.0% |

### 6.3 Security
- mTLS giữa services
- PII encrypted at-rest (AES-256) + in-transit (TLS 1.3)
- Card tokenization (PCI DSS compliant)
- HMAC SHA512 webhook verification
- Audit log immutable cho admin actions
- Fraud detection (rule + ML) tích hợp checkout

### 6.4 Compliance (Vietnam)
- KYC/AML: Luật PCRT 2022
- Data residency: NĐ 53/2022 + NĐ 13/2023
- Payment license: Giấy phép trung gian thanh toán NHNN
- E-commerce: Đăng ký sàn TMĐT Bộ Công Thương
- Invoice: Hóa đơn điện tử TT 78/2021

---

## 7. Infrastructure & DevOps

### 7.1 Project Structure
```
SuperApp/
├── superapp-backend/     Spring Boot (Gradle Multi-Module, 20 modules)
├── superapp-web/         React + Vite + TypeScript
├── superapp-ai/          Python FastAPI (chatbot, recommend, fraud, image search)
├── infrastructure/       MySQL, Qdrant, Nginx, Prometheus, Grafana
├── docs/                 Documentation
└── .github/workflows/    CI/CD (GitHub Actions)
```

### 7.2 Docker Services
| Service | Port | Purpose |
|---|---|---|
| MySQL 8.0 | 3306 | Primary database |
| Redis 7.0 | 6379 | Cache, geo, rate limit |
| MinIO | 9000 | Object storage (S3) |
| Qdrant | 6333 | Vector search |
| Spring Boot | 8080 | Backend API |
| FastAPI | 8000 | AI services |
| React (Vite) | 5173 | Frontend dev |
| Nginx | 80/443 | Reverse proxy, SSL |
| Prometheus | 9090 | Metrics collection |
| Grafana | 3000 | Dashboards |

### 7.3 CI/CD Pipeline
1. Backend tests (Gradle + JUnit)
2. Frontend tests (Vitest)
3. AI tests (Pytest)
4. Security scan (Trivy)
5. Docker image build & push
6. Staging deployment

---

## 8. Sprint Roadmap (36 Sprints)

### Phase 1: Foundation (S1–S5)
| Sprint | Modules | Deliverables |
|---|---|---|
| S1 | actuator | Health check, info, Prometheus endpoint |
| S2 | identity | Register, /users/me skeleton |
| S3 | session | Login (password + OTP), refresh, sessions |
| S4 | user | Profile, addresses, KYC, privacy, device tokens |
| S5 | identity | RBAC (roles/permissions), password change, 2FA, OAuth |

### Phase 2: Commerce (S6–S14)
| Sprint | Modules | Deliverables |
|---|---|---|
| S6–S7 | catalog | Categories, shops, products, SKUs, images, Q&A |
| S8 | cart | Cart CRUD, saved-for-later |
| S9 | promotion+cart | Voucher preview stub, cart voucher preview |
| S10–S11 | order | Full order lifecycle, merchant order management |
| S12 | payment | Payment methods, charge, VNPay webhook |
| S13 | returns | Disputes, returns, admin resolution |
| S14 | review | Reviews, images, reply, report, helpful |

### Phase 3: Platform (S15–S20)
| Sprint | Modules | Deliverables |
|---|---|---|
| S15 | chat | REST chat, attachments, block, recall |
| S16 | chat | WebSocket realtime (typing, read receipt) |
| S17 | notification | Full notification + WebSocket inbox |
| S18–S20 | ai | Chatbot (sessions, messages, streaming, feedback, FAQ ingest) |

### Phase 4: Mobility (S21–S26)
| Sprint | Modules | Deliverables |
|---|---|---|
| S21 | driver+geo | Driver registration, vehicles, online/offline, geo APIs |
| S22 | driver | Job dispatch, accept/reject/deliver (⚠️ HIGH RISK 1.5x) |
| S23–S24 | ride | Ride booking, multi-stop, tracking, rating, parcels |
| S25–S26 | food | Restaurants, menus, food orders, group orders |

### Phase 5: Finance & Advanced (S27–S36)
| Sprint | Modules | Deliverables |
|---|---|---|
| S27 | merchant+payment | Merchant full, MoMo/ZaloPay webhooks |
| S28 | wallet | Balance, transactions, topup/withdraw, bank accounts |
| S29 | wallet+promotion | Wallet 2FA TOTP, voucher/flash sale/loyalty (⚠️ HIGH RISK) |
| S30 | ai | Recommendations (L1+L3 blend, cold start) |
| S31 | ai | ALS demo, admin train |
| S32 | ai | Fraud detection (internal, /checkout/preview) |
| S33 | search+ai | Image search (CLIP + Qdrant) |
| S34 | admin | Full admin dashboard, moderation, audit |
| S35 | search | FTS products/restaurants, autocomplete, trending |
| S36 | monitoring | Prometheus metrics + Grafana dashboards |

---

## 9. Risk Analysis

### 9.1 Technical Risks
| Risk | Impact | Mitigation |
|---|---|---|
| Flash sale oversell | High | Redis atomic DECRBY + payment timeout rollback |
| Wallet race condition | Critical | @Version optimistic lock + retry |
| Driver dispatch latency | High | Redis GEO + WebSocket push, không polling |
| Payment webhook duplicate | Medium | webhook_events.external_id UNIQUE dedup |
| AI service downtime | Medium | Circuit breaker + fallback (non-AI recommendations) |

### 9.2 Business Risks
| Risk | Impact | Mitigation |
|---|---|---|
| Payment license delay | Critical | White-label partnership T1–T18 |
| Low merchant supply | High | Pilot 1 quận, geofence |
| High burn rate | High | Go/no-go gate mỗi phase |
| Data protection (NĐ 13) | High | DPO từ T1, audit nội bộ mỗi quý |

---

## 10. Tổng Kết

SuperApp là một hệ thống **Modular Monolith** với 20 bounded contexts, được thiết kế để phục vụ 3 trụ cột chính: **Marketplace, Delivery, FinTech**. Hệ thống sử dụng kiến trúc phân tầng rõ ràng:

1. **Foundation Layer** — Identity, Session, User: nền tảng xác thực và profile
2. **Commerce Layer** — Catalog → Cart → Order → Returns → Review: luồng mua sắm end-to-end
3. **Finance Layer** — Payment, Wallet, Promotion, Merchant: xử lý tài chính
4. **Mobility Layer** — Driver, Ride, Food: giao vận và di chuyển
5. **Platform Layer** — Chat, Notification, Search, AI, Admin: hỗ trợ nền tảng

**Design philosophy:** Wallet-first, API-first, Idempotent everywhere, Compliance by design.

**Target Year 1:** 200K MAU, Wallet TPV 50 tỷ/tháng, 275 API endpoints operational.

---

*Generated: 2026-05-30 · SuperApp System Analysis v1.0*
