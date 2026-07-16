# SuperApp Plan v2.2.1 — 20 module bounded-context, 36 sprint (restructured for Gradle multi-module)

> **Bản này cấp trúc lại `plan-v2-2-1-final.md` để match Gradle multi-module structure của SuperApp project.**
> Nội dung kỹ thuật GIỮA NGUYÊN, chỉ điều chỉnh paths và folder organization.

---

## Context — vì sao có v2.2

Review v2.1 phát hiện thêm các vấn đề còn tồn:

1. **Timeline 26 tuần vẫn không đủ** cho 17 module / 95 entity / 190 endpoint / 4 store / 3 AI service nếu giữ chất lượng portfolio-grade.
2. **Vài "single-responsibility module" thực ra là megamodule**: `order` 14 bảng, `auth` 11 bảng.
3. **Dispatch chỉ có ở `ride`**, food cũng cần match driver nhưng plan không nói.
4. **Recommend L2 ALS train Amazon dataset** nhưng catalog SuperApp là seed riêng — recommendation không meaningful.
5. **Admin "đọc qua *Service"** không khả thi với aggregate cross-module.
6. **ApplicationEventPublisher mặc định sync** — payment webhook listener fail sẽ rollback caller transaction.
7. **CSP `default-src 'self'`** sẽ vỡ FE (Goong tile, MinIO presigned, Tailwind inline).
8. **Stock "MySQL source of truth" + Redis flash DECR** mâu thuẫn — trong flash window Redis mới là source.
9. **CompletableFuture dispatch registry là in-memory** — single-instance only, plan không nói rõ.
10. **Migration FK ordering cross-module** chưa được kiểm.

**Quyết định v2.2** (đã chốt):
- Timeline: **26 → 36 sprint × 1 tuần** (~9 tháng, 1 dev fulltime).
- Module: **17 → 20 bounded-context module**.
- Dispatch: **DriverJob + DispatchService cùng thuộc `driver`**. Ride/food/parcel chỉ consumer.
- Recommend L2: **demo trên `/ai-demo/als` trang riêng**, production SuperApp dùng L1 + content-based Qdrant (L3) — bỏ ALS khỏi production blend.
- Module split: **`auth` → `identity` + `session`**; **`order` → `cart` + `order` + `returns`**.
- Event semantics: **default `@TransactionalEventListener(AFTER_COMMIT) + @Async`**.
- Admin: **read-only query layer riêng `module-admin/query/`** cho aggregate cross-module.

Outcome mong đợi sau 36 tuần: demo đầy đủ e-commerce + ride + food + delivery + wallet + 3 AI service + admin, deploy bằng Docker Compose, CI xanh, monitoring cơ bản.

---

## Mục lục

1. [Quyết định kiến trúc đã chốt](#1-quyết-định-kiến-trúc-đã-chốt)
2. [NFR & ràng buộc](#2-nfr--ràng-buộc)
3. [20 module bounded-context](#3-20-module-bounded-context)
4. [Cấu trúc Gradle multi-module](#4-cấu-trúc-gradle-multi-module)
5. [Stack chi tiết](#5-stack-chi-tiết)
6. [Datastore layout (4 store)](#6-datastore-layout)
7. [Entity (95) — thay đổi vs v2.1](#7-entity--thay-đổi-vs-v21)
8. [API conventions (fixed)](#8-api-conventions-fixed)
9. [API list — thay đổi vs v2.1](#9-api-list--thay-đổi-vs-v21)
10. [AI service v2 (Qdrant-based)](#10-ai-service-v2-qdrant-based)
11. [Module flow — đầy đủ + event semantics + admin read](#11-module-flow)
12. [Lộ trình 36 sprint](#12-lộ-trình-36-sprint)
13. [Testing strategy](#13-testing-strategy)
14. [CI/CD pipeline](#14-cicd-pipeline)
15. [Migration & schema versioning + FK ordering](#15-migration--schema-versioning)
16. [Critical files](#16-critical-files)
17. [Verification per phase](#17-verification-per-phase)
18. [Lưu ý quan trọng](#18-lưu-ý-quan-trọng)
19. [Summary v1 / v2.1 / v2.2](#19-summary)

---

## 1. Quyết định kiến trúc đã chốt

| Mục | Chốt v2.2 | Khác v2.1 |
|---|---|---|
| FE | React 18 + Vite + TS + RTK + TanStack Query + Tailwind | giữ |
| BE | Spring Boot 3.2 Modular Monolith (Gradle multi-module) | giữ |
| AI | Python 3.11 + FastAPI | giữ |
| OLTP DB | MySQL 8 (InnoDB, utf8mb4_0900_ai_ci) | giữ |
| Vector DB | Qdrant (HNSW + cosine) | giữ |
| Cache/realtime | Redis 7 | giữ |
| Object storage | MinIO | giữ |
| Message bus | Spring `ApplicationEventPublisher` | giữ |
| Event default | **`@TransactionalEventListener(AFTER_COMMIT)` + `@Async`** | **mới** |
| LLM | OpenAI gpt-4o-mini qua `LlmClient` | giữ |
| Embedding | OpenAI `text-embedding-3-small` (1536d) | giữ |
| Map | Goong Maps | giữ |
| Payment | VNPay sandbox MVP → Momo + ZaloPay Phase 2 | giữ |
| Push | Mock WS → FCM Phase 2 | giữ |
| Modular monolith | **20 module bounded-context** | **đổi (v2.1: 17)** |
| Dispatch owner | **`module-driver` (DriverJob + DispatchService)** | **đổi (v2.1: `ride`)** |
| Datastore count | 4 (MySQL + Redis + Qdrant + MinIO) | giữ |
| Timeline | **36 sprint × 1 tuần** | **đổi (v2.1: 26)** |
| Recommend L2 | **Demo `/ai-demo/als` Amazon, không serve production** | **đổi (v2.1: blend production)** |
| Recommend production | **L1 popularity + L3 content-based Qdrant (blend 0.4/0.6)** | đổi |
| Admin cross-module read | **Read-only query layer riêng `module-admin/query/`** | **mới** |
| Test coverage | Pragmatic ~50% service + 15 IT + Postman | giữ |
| Permission enforcement | Spring `@PreAuthorize` + `PermissionEvaluator` | giữ |

---

## 2. NFR & ràng buộc

### 2.1. Ràng buộc
Portfolio-grade, không deploy thương mại. Payment sandbox. SMS console log. FCM via WS broadcast. KYC duyệt thủ công. Fraud train trên synthetic. Recommend L2 demo trang riêng (Amazon Reviews public dataset).

### 2.2. NFR target

| Loại | Target |
|---|---|
| Availability | Best-effort dev |
| API latency p95 | < 300ms CRUD, < 1.5s search FTS, < 2.5s AI (first token < 800ms) |
| Throughput | 100 concurrent (k6) |
| Security | OWASP Top 10; JWT HS256 1h + refresh 7d rotation; BCrypt 12; rate limit 100 req/min/IP; CORS whitelist; HTTPS-only prod |
| **CSP** | **Whitelist cụ thể, không `'self'` thuần (xem chi tiết bên dưới)** |
| Privacy | Soft-delete user; hard-delete cron 30d |
| i18n | BE trả `code`, FE map vi/en |
| Observability | JSON logs + correlation-id; Prometheus + Grafana từ S36 |
| Backup | `mysqldump` daily + Qdrant snapshot |
| Cost ceiling | < $25/tháng (giả định ≤ 500 chat/ngày) |

**CSP whitelist cụ thể**:
```
default-src 'self';
img-src 'self' data: blob: <minio-domain> tiles.goong.io;
connect-src 'self' <api-domain> <ws-domain>;
style-src 'self' 'unsafe-inline';   # Tailwind/React inline cần
script-src 'self';
font-src 'self' data:;
frame-ancestors 'none';
```

**Caveat `'unsafe-inline'` cho `style-src`** (v2.2.1):
- Lý do giữ: Tailwind compile-time OK, nhưng nhiều React lib (Headless UI, Radix, react-select) inject **runtime inline style** không tránh được.
- Trade-off: chấp nhận cho portfolio-grade. **OWASP red flag** — cần document.
- Production thật nên chuyển sang **nonce-based CSP** (Spring middleware generate nonce mỗi request, FE inject vào `<style>` tag) — future-work, KHÔNG trong scope.
- Bắt buộc: README security section ghi rõ trade-off này + audit OWASP scanner sẽ flag.

### 2.3. Risk register

| Risk | Mitigation |
|---|---|
| Scope creep | Cắt buffer feature ở S33–34 nếu chậm (xem 12) |
| AI cost overrun | Cache embedding Redis 7d + token quota/day + circuit breaker |
| Webhook spoof | HMAC verify + IP allowlist + `webhook_events.externalId UNIQUE` |
| Driver location overload | WS batch 5s + Redis GEO; REST fallback rate 30/min |
| Qdrant down | Fallback BE trả top popular thay vì 5xx |
| OpenAI rate limit | Retry exponential + queue + circuit breaker; cache embedding |
| Synthetic recommend data yếu | L2 ALS demo trang riêng (Amazon); production L1+L3 không phụ thuộc ALS |
| MySQL FTS chậm > 1M products | Portfolio scale seed ~10k products; ghi caveat README |
| **20 module quá nhiều cho 1 dev** | **Pre-define API interface trước; tuần tự không nhảy module** |
| **Event listener fail rollback transaction** | **Default `@TransactionalEventListener(AFTER_COMMIT) + @Async` cho side-effect; sync chỉ khi explicit** |
| **Single-node dispatch (CompletableFuture in-memory)** | **Document single-instance only; multi-instance là future-work** |
| **CSP `'self'` vỡ FE** | **Whitelist domain ngay từ đầu (Goong tile, MinIO presigned, inline style cho Tailwind)** |

---

## 3. 20 module bounded-context

Mỗi module có **1 bounded context cohesive**, owner data của riêng nó, expose interface `*Service` qua `module-<name>/src/main/java/com/superapp/<name>/api/`. Không module nào "biết" về schema của module khác.

| # | Module Gradle | Chuyên môn | Owns (entity chính) | Exposes |
|---|---|---|---|---|
| 1 | `module-identity` | User account, role, permission, 2FA, OAuth | users, roles, permissions, role_permissions, user_roles, user_2fa, oauth_accounts | `IdentityService`, `RoleService`, `UserContext` |
| 2 | `module-session` | Login, OTP, refresh token, brute-force, sessions | refresh_tokens, user_sessions, otp_records, login_attempts | `SessionService`, `OtpService`, `LoginService` |
| 3 | `module-user` | Profile, address, KYC, privacy, device token | addresses, kyc_documents, kyc_history, user_privacy, device_tokens | `UserService`, `AddressService`, `KycService` |
| 4 | `module-catalog` | Category, Shop, Product, SKU, Q&A, favorites, stock optimistic | categories, shops, shop_followers, products, skus, product_images, product_attributes, product_favorites, product_questions, product_answers | `ProductService`, `ShopService`, `CategoryService`, `StockService` |
| 5 | `module-cart` | Cart, items, saved-for-later, voucher preview | carts, cart_items, saved_cart_items | `CartService` |
| 6 | `module-order` | Order lifecycle, items, history, shipments, invoice, tip, checkout coordinator | orders, order_items, order_history, shipments, invoices, order_tips | `OrderService`, `CheckoutService` |
| 7 | `module-returns` | Dispute, return, return items | order_disputes, order_dispute_messages, order_returns, order_return_items | `ReturnService`, `DisputeService` |
| 8 | `module-merchant` | Merchant onboarding, payout, shipping config, bulk import | merchants, merchant_payouts, shipping_methods, bulk_import_jobs | `MerchantService`, `PayoutService` |
| 9 | `module-driver` | **Driver + DriverJob + DispatchService unified** + vehicle, online status, earning, incentive, location history | drivers, vehicles, driver_jobs, driver_earnings, driver_incentives, driver_incentive_progress, driver_location_history | `DriverService`, `DriverJobService`, `DispatchService`, `EarningService` |
| 10 | `module-ride` | Ride booking (consumer dispatch), location, multi-stop, parcel | rides, ride_stops, ride_locations, ride_ratings, parcels | `RideService`, `ParcelService` |
| 11 | `module-food` | Restaurant, menu, food order (consumer dispatch), group order, food promo | cuisines, restaurants, restaurant_favorites, menus, menu_items, menu_options, menu_option_values, food_orders, food_order_items, food_order_item_options, group_food_orders, group_food_order_participants, food_promotions | `RestaurantService`, `FoodOrderService` |
| 12 | `module-payment` | Payment gateway, webhook, refund, retry | payments, transactions, payment_methods, bank_accounts, refunds, webhook_events, payment_retries | `PaymentService`, `RefundService` |
| 13 | `module-wallet` | Wallet balance, topup/withdraw/transfer (double-entry), KYC tier limit, QR | wallets, wallet_transactions, wallet_limits, wallet_qr_tokens | `WalletService` |
| 14 | `module-promotion` | Voucher, flash sale, loyalty, banner | vouchers, user_vouchers, promotions, flash_sales, flash_sale_items, loyalty_points, loyalty_rewards, loyalty_redemptions, banners | `VoucherService`, `FlashSaleService`, `LoyaltyService` |
| 15 | `module-review` | Review/rating, helpful vote, report, reply | reviews, review_images, review_replies, review_reports, review_helpful | `ReviewService` |
| 16 | `module-chat` | Conversation, message, attachment, block, recall | conversations, conversation_participants, messages, message_attachments, chat_blocks | `ChatService` |
| 17 | `module-notification` | In-app notification, preferences, DND, FCM bridge | notifications, notification_preferences, notification_dnd_schedules | `NotificationService` (listen events) |
| 18 | `module-search` | FTS, suggest, trending, image search bridge | search_history, trending_keywords | `SearchService` |
| 19 | `module-ai` | Bridge Java → Python AI (chatbot/recommend/fraud/image) | ai_sessions, ai_messages, ai_feedback, faq_documents (meta), fraud_alerts, fraud_feature_logs | `ChatbotClient`, `RecommendClient`, `FraudClient`, `ImageSearchClient` |
| 20 | `module-admin` | Admin tools, moderation, settings, audit reader, **read-only cross-module query layer** | admin_settings, moderation_items, audit_logs_critical, audit_logs | `AdminService` + `module-admin/query/*ReadRepository` |

> Note: `DriverJob` + `DispatchService` **cùng thuộc `module-driver`** — dispatch ledger và matching logic gắn liền với resource (driver), ride/food/parcel chỉ là `refId` consumer.

### 3.1. Sơ đồ phụ thuộc

```
                                  module-admin (read mọi nơi qua *ReadRepository riêng)
                                     │
        ┌───────────────────────────┴───────────────────────────┐
        │                                                       │
  module-catalog ──▶ module-cart ──▶ module-order ──▶ module-payment ──▶ module-wallet            module-ai
                           │  ▲       ▲          ▲                  ▲
                           │  │       │          │                  │
                           │  │   webhook   wallet QR        chatbot/recommend/
                           │  │                                fraud/image
                           │  ├──▶ module-returns (sau DELIVERED)
                           │  │
                           │  └──▶ module-review (sau DELIVERED)
                           │
                      module-promotion (voucher preview cart, claim API riêng)
                           │
                      module-notification ◀── @TransactionalEventListener(AFTER_COMMIT) tất cả domain event
                           │
                      module-chat ─ (REST + WS STOMP)
                           │
                      module-search ── module-catalog/module-food (FTS + Qdrant)
                           │
        ┌───────────────────┴───────────────────┐
        │                                       │
   module-ride ──▶ module-driver.DispatchService ◀── module-food
   (RideService, ParcelService)   (FoodOrderService)
                           │
                      module-driver (owns DriverJob, matching, GEO)
                           │
                      module-identity + module-session + module-user (foundation)
```

Quy tắc:
- Mũi tên `A ──▶ B`: A gọi `B.apiService.*()`. Không gọi ngược.
- `module-ride`/`module-food` KHÔNG owns dispatch — chỉ gọi `module-driver.DispatchService.requestJob(...)`.
- `module-notification` chỉ listen event, không bị gọi trực tiếp.
- `module-identity`/`module-session`/`module-user` là foundation: gần như mọi module dùng `UserContext`.
- `module-admin` đọc cross-module qua **read-only query layer riêng** (xem 11.10) — KHÔNG ép qua *Service.

---

## 4. Cấu trúc Gradle multi-module

```
SuperApp/ (root)
├── build.gradle                          # Root Gradle config
├── settings.gradle                       # Module declarations
├── docker-compose.yml
├── docker-compose.dev.yml
├── .env.example
├── README.md
│
├── superapp-backend/                     # Backend aggregator
│   ├── build.gradle                      # Backend parent pom (declare common, all 20 modules)
│   ├── Dockerfile
│   ├── Dockerfile.prod
│   │
│   ├── common/                           # Shared library module
│   │   ├── build.gradle
│   │   └── src/main/java/com/superapp/common/
│   │       ├── config/
│   │       │   ├── SecurityConfig.java
│   │       │   ├── JwtConfig.java
│   │       │   ├── SwaggerConfig.java
│   │       │   ├── RedisConfig.java
│   │       │   ├── WebSocketConfig.java
│   │       │   ├── CorsConfig.java
│   │       │   ├── CspFilter.java
│   │       │   ├── AsyncConfig.java
│   │       │   ├── RateLimitConfig.java
│   │       │   └── QdrantConfig.java
│   │       ├── security/
│   │       │   ├── JwtTokenProvider.java
│   │       │   ├── JwtAuthenticationFilter.java
│   │       │   ├── WebSocketAuthInterceptor.java
│   │       │   ├── CustomUserDetails.java
│   │       │   └── CustomPermissionEvaluator.java
│   │       ├── idempotency/
│   │       │   ├── IdempotencyFilter.java
│   │       │   └── IdempotencyStore.java
│   │       ├── ratelimit/
│   │       │   └── RateLimitFilter.java
│   │       ├── exception/
│   │       │   ├── GlobalExceptionHandler.java
│   │       │   ├── BusinessException.java
│   │       │   └── ErrorCode.java
│   │       ├── dto/
│   │       │   ├── ApiResponse.java
│   │       │   ├── PageResponse.java
│   │       │   ├── CursorResponse.java
│   │       │   └── ErrorResponse.java
│   │       ├── audit/
│   │       │   ├── BaseEntity.java
│   │       │   ├── AuditorAwareImpl.java
│   │       │   └── AuditLogger.java
│   │       ├── jpa/
│   │       │   └── JsonConverter.java
│   │       └── util/
│   │           ├── DateUtil.java
│   │           ├── GeoUtil.java
│   │           ├── PhoneValidator.java
│   │           └── HmacUtil.java
│   │
│   ├── module-identity/                  # Module 1
│   │   ├── build.gradle
│   │   └── src/main/java/com/superapp/identity/
│   │       ├── controller/
│   │       ├── service/
│   │       ├── repository/
│   │       ├── entity/
│   │       ├── dto/
│   │       ├── event/
│   │       └── api/
│   │
│   ├── module-session/                   # Module 2
│   │   └── build.gradle, src/...
│   │
│   ├── module-user/                      # Module 3
│   │   └── build.gradle, src/...
│   │
│   ├── module-catalog/                   # Module 4
│   │   └── build.gradle, src/...
│   │
│   ├── module-cart/                      # Module 5
│   │   └── build.gradle, src/...
│   │
│   ├── module-order/                     # Module 6
│   │   └── build.gradle, src/...
│   │
│   ├── module-returns/                   # Module 7
│   │   └── build.gradle, src/...
│   │
│   ├── module-merchant/                  # Module 8
│   │   └── build.gradle, src/...
│   │
│   ├── module-driver/                    # Module 9
│   │   └── build.gradle, src/...
│   │
│   ├── module-ride/                      # Module 10
│   │   └── build.gradle, src/...
│   │
│   ├── module-food/                      # Module 11
│   │   └── build.gradle, src/...
│   │
│   ├── module-payment/                   # Module 12
│   │   └── build.gradle, src/...
│   │
│   ├── module-wallet/                    # Module 13
│   │   └── build.gradle, src/...
│   │
│   ├── module-promotion/                 # Module 14
│   │   └── build.gradle, src/...
│   │
│   ├── module-review/                    # Module 15
│   │   └── build.gradle, src/...
│   │
│   ├── module-chat/                      # Module 16
│   │   └── build.gradle, src/...
│   │
│   ├── module-notification/              # Module 17
│   │   └── build.gradle, src/...
│   │
│   ├── module-search/                    # Module 18
│   │   └── build.gradle, src/...
│   │
│   ├── module-ai/                        # Module 19
│   │   └── build.gradle, src/...
│   │
│   ├── module-admin/                     # Module 20
│   │   ├── build.gradle
│   │   └── src/main/java/com/superapp/admin/
│   │       ├── controller/
│   │       ├── service/
│   │       ├── query/                    # *ReadRepository cross-module, ONLY SELECT
│   │       ├── dto/
│   │       └── api/
│   │
│   └── src/main/
│       ├── java/com/superapp/
│       │   └── SupperAppApplication.java       # Main Spring Boot class
│       │
│       └── resources/
│           ├── application.yml
│           ├── application-dev.yml
│           ├── application-prod.yml
│           ├── messages_vi.properties
│           ├── messages_en.properties
│           └── db/migration/
│               └── Flyway: V001..V023
│
├── superapp-web/                         # React + Vite + TS
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   ├── src/api/
│   │   ├── axiosClient.ts
│   │   ├── sseClient.ts
│   │   └── wsClient.ts
│   ├── src/features/
│   │   ├── auth/, catalog/, cart/, order/, payment/, etc.
│   ├── src/pages/
│   │   └── ai-demo/als/                  # trang demo L2 riêng
│   ├── src/i18n/
│   │   ├── vi.json
│   │   └── en.json
│   └── src/App.tsx
│
├── superapp-ai/                          # Python FastAPI
│   ├── pyproject.toml
│   └── app/
│       ├── main.py
│       ├── chatbot/
│       ├── recommend/
│       ├── fraud/
│       ├── image_search/
│       └── shared/
│
├── infrastructure/
│   ├── mysql/
│   │   └── init.sql
│   ├── qdrant/
│   │   ├── collections-init.sh
│   │   └── qdrant.conf
│   ├── nginx/
│   │   ├── nginx.dev.conf
│   │   ├── nginx.prod.conf
│   │   ├── nginx.web.conf
│   │   └── certs/
│   ├── monitoring/
│   │   ├── prometheus.yml
│   │   └── grafana/
│   │       └── provisioning/
│   └── alerting/
│       └── alerts.yml
│
├── docs/
│   ├── 00-overview.md
│   ├── 01-business-requirements.md
│   ├── 02-use-cases/
│   ├── 04-domain-design/
│   ├── 06-api-design/
│   ├── skeleton/
│   └── learning/
│
└── .github/
    └── workflows/
        └── ci-cd.yml
```

### 4.1. Gradle Module Binding

**Root `settings.gradle`** phải declare tất cả 21 sub-module:
```groovy
rootProject.name = 'SuperApp'

include 'superapp-backend'
include 'superapp-backend:common'
include 'superapp-backend:module-identity'
include 'superapp-backend:module-session'
include 'superapp-backend:module-user'
// ... (tất cả 20 module-*)
include 'superapp-backend:module-admin'
include 'superapp-web'
include 'superapp-ai'
```

**Backend `superapp-backend/build.gradle`** aggregate common + tất cả modules:
```groovy
dependencies {
    subprojects.forEach { project ->
        if (project.name != 'superapp-backend') {
            api project(":superapp-backend:${project.name}")
        }
    }
}
```

### 4.2. Nguyên tắc cross-module (bắt buộc)

- Module A chỉ `@Autowired` interface trong `module-<b>/src/main/java/com/superapp/<b>/api/`. Implementation ở `module-<b>/service/` private package.
- **Cấm**: `@Autowired` Repository của module khác.
- **Exception duy nhất**: `module-admin/src/main/java/com/superapp/admin/query/*ReadRepository` được SELECT cross-module (KHÔNG INSERT/UPDATE/DELETE).
- DTO inter-module: `module-<name>/src/main/java/com/superapp/<name>/api/dto/`. Không truyền JPA entity.
- Event DTO: `module-<name>/src/main/java/com/superapp/<name>/event/` + listener trong module subscribe.
- Mỗi module có `package-info.java` ghi rõ public boundary.

---

## 5. Stack chi tiết

| Layer | Công nghệ |
|---|---|
| FE | React 18, Vite, TypeScript 5, Redux Toolkit, TanStack Query, TailwindCSS, React Router v6, react-i18next, `@stomp/stompjs`, Native EventSource |
| BE | Spring Boot 3.2, Spring Security, Spring Data JPA (Hibernate 6), Spring WebSocket (STOMP), Spring Validation, MapStruct, Lombok, Flyway, bucket4j, Resilience4j |
| Build BE | Gradle (multi-module, Java 21) |
| OLTP | MySQL 8 (InnoDB, utf8mb4_0900_ai_ci, FULLTEXT WITH PARSER ngram, JSON functional index, RANGE partition time-series) |
| Cache + realtime | Redis 7 (session, OTP, geo, cart, rate-limit, idempotency, webhook dedupe, embedding cache, dispatch pub/sub) |
| Vector | Qdrant (`faq_chunks`, `product_embeddings`, `food_embeddings`, `image_embeddings`; HNSW + cosine) |
| Object | MinIO (S3-compatible) |
| AI | Python 3.11, FastAPI, Uvicorn, httpx, openai SDK, sentence-transformers (CLIP), scikit-learn (Isolation Forest), implicit (ALS) |
| LLM | OpenAI gpt-4o-mini qua `LlmClient` adapter |
| Embedding | OpenAI `text-embedding-3-small` (1536d, cosine) |
| Map | Goong Maps |
| Payment | VNPay sandbox MVP → Momo + ZaloPay sandbox Phase 2 |
| Email | MailHog dev → SendGrid Phase 2 |
| Push | WS broadcast dev → FCM Phase 2 |
| Observability | Spring Actuator + Micrometer + Prometheus + Grafana (S36+) |
| DevOps | Docker, Docker Compose, GitHub Actions |

---

## 6. Datastore layout

### 6.1. MySQL — ≈ 90 bảng / 95 entity, mapping 1-1 với 20 module

Mỗi module owns table riêng (mục 3). Vector embedding KHÔNG lưu MySQL — chỉ metadata + id.

### 6.2. Redis key patterns
```
session:{userId}                   string (24h)
otp:{phone}:{purpose}              string (5')
cart:{userId}                      hash   (7d)   — write-through MySQL
geo:drivers:online                 geo    — GEOADD/GEOSEARCH
rate_limit:{ip}:{endpoint}         bucket4j
idem:{key}                         string (24h)
webhook_seen:{provider}:{txId}     string (7d)
recommend:user:{userId}            hash   (1h)
flash_sale:{id}:stock              int    — DECR (source of truth TRONG flash window)
trending:keywords                  zset   (24h rotate)
embedding_cache:{sha256(text)}     string (7d)
ai_budget:{date}                   int    — token spend
ws_presence:{userId}               set
dispatch:job:{jobId}:result        pub/sub  — driver accept signal
```

### 6.3. Qdrant collections
```
faq_chunks         vector_size=1536, distance=Cosine
                   payload: { document_id, chunk_index, content, source_url }
product_embeddings vector_size=1536, distance=Cosine
                   payload: { sku_id, category_id, shop_id, price, in_stock }
food_embeddings    vector_size=1536, distance=Cosine
                   payload: { menu_item_id, restaurant_id, cuisine_ids[] }
image_embeddings   vector_size=512  (CLIP ViT-B-32), distance=Cosine
                   payload: { sku_id, image_url }
```
HNSW: `m=16, ef_construct=128, ef_search=64`. Snapshot daily.

### 6.4. MinIO buckets
`avatars/`, `products/`, `shops/`, `kyc/` (private, signed URL), `chat/`, `invoices/`, `bulk-imports/`, `model-artifacts/` (ALS pkl Amazon dataset).

---

## 7. Entity — thay đổi vs v2.1

Giữ 95 entity v2.1 với điều chỉnh:

- **`DriverJob` thuộc `module-driver`** (xác nhận); **`DispatchService` cũng thuộc `module-driver` API**. Method chính: `requestJob(type, refId, pickupLocation, vehicleType, expiresPerOffer)`.
- **`DriverJob.refId` polymorphic** (v2.2.1): refId trỏ ride/food_order/parcel theo `type`. **KHÔNG có DB-level FK constraint** trên refId (target table thay đổi theo type). Integrity ở **application layer**: `DriverJobService.createOffer()` BẮT BUỘC validate refId tồn tại trong bảng tương ứng (ride/food_orders/parcels) trước khi INSERT, throw 422 nếu không. Orphan cleanup: cron daily check `driver_jobs` có refId mất → mark `status=INVALID`. Integration test phải cover case `createOffer` với refId không tồn tại → reject 422.
- **Bỏ field**: `FaqChunk.embedding`, `ProductEmbedding.embedding` (chuyển Qdrant).
- **`DriverEarning`**: `jobId` FK → `DriverJob` (thay rideId/foodOrderId nullable).
- **`OrderReturn`**: RETURNED chỉ từ DELIVERED/COMPLETED (sửa B7); chuyển sang module `module-returns`.
- **`Payment`**: cột `gateway` → `paymentMethod`, enum {VNPAY, MOMO, ZALOPAY, WALLET, COD}.
- **`Voucher`**: thêm `idempotencyKey` UNIQUE per request, tách rõ business uniqueness `code`.
- Bỏ claim "3DS-ready" trong `Payment`.

**Module re-assign sau split**:
- `users`, `roles`, `permissions`, `role_permissions`, `user_roles`, `user_2fa`, `oauth_accounts` → `module-identity`.
- `refresh_tokens`, `user_sessions`, `otp_records`, `login_attempts` → `module-session`.
- `carts`, `cart_items`, `saved_cart_items` → `module-cart`.
- `orders`, `order_items`, `order_history`, `shipments`, `invoices`, `order_tips` → `module-order`.
- `order_disputes`, `order_dispute_messages`, `order_returns`, `order_return_items` → `module-returns`.

---

## 8. API conventions (fixed)

### 8.1. Base & versioning
- `/api/v1` prefix. Major bump khi breaking. Coexist ≥ 3 tháng.

### 8.2. Auth
- HTTP: `Authorization: Bearer <jwt>` (HS256, 1h).
- Refresh: `POST /auth/refresh-token` → rotate cả 2, revoke cũ ngay.
- WS: STOMP CONNECT frame header `Authorization: Bearer <token>`. Subprotocol fallback dev only (caveat: token vào log).

### 8.3. Response envelope
```json
{ "success": true, "code": "OK", "message": null, "data": {}, "timestamp": "...", "traceId": "..." }
```

### 8.4. Pagination
- Offset: `?page=0&size=20&sort=createdAt,desc`.
- Cursor: `?cursor=<opaque>&limit=20`.
- 1 endpoint = 1 kiểu.

### 8.5. Idempotency vs business uniqueness — tách rõ
- Header `Idempotency-Key: <uuid>` cho POST tạo resource / side-effect.
- Filter lưu Redis `idem:{key}` TTL 24h.
- Business uniqueness là khái niệm riêng:
  - Voucher `code` duplicate cross-user → 409.
  - Same user claim voucher 2 lần → 200.
  - Webhook `externalId` UNIQUE dedupe ở DB layer.

### 8.6. Error code (~80 mã)
Giữ nguyên v2.1 (OK, VALIDATION_ERROR, UNAUTHORIZED, FORBIDDEN, NOT_FOUND, CONFLICT, BUSINESS_RULE_VIOLATED, RATE_LIMITED, INTERNAL_ERROR, UPSTREAM_ERROR, SERVICE_UNAVAILABLE...).

### 8.7. Rate limit
- Default: 100/min/IP anon, 500/min/user auth.
- Sensitive (`/auth/login`, `/auth/otp/send`): 5/min/IP.
- Headers: `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `X-RateLimit-Reset`.

### 8.8. Naming
- Plural collection (`/orders`).
- Sub-resource (`/orders/{id}/items`).
- Action: `/orders/{id}/cancel`.
- Personal: `/users/me/...`.

### 8.9. Webhook & SSE
- Webhook: `/api/webhooks/<provider>` (IP allowlist).
- SSE: POST + `Accept: text/event-stream`.

---

## 9. API list — thay đổi vs v2.1

Enumerate đầy đủ trong `plan.md` ra **270 HTTP + 5 WS = 275 endpoint** (cao hơn ước lượng "~190" v2.1 do liệt kê đủ CRUD + admin variants). Điều chỉnh chính so với v2.1:

- **Bỏ "3DS"** trong `/payments/charge`, `/payments/methods`.
- **Thêm** `POST /admin/users/{id}/roles` + `DELETE /admin/users/{id}/roles/{roleName}`.
- **Thêm** `GET /admin/refunds/{id}` (detail).
- **Tách** `/auth/login/otp` → `POST /auth/login/otp/start` + `POST /auth/login/otp/verify`.
- **Đổi** `/users/me/privacy`: GET + PUT riêng.
- **Driver jobs unified** (thuộc module `module-driver`):
  - `GET /driver/me/jobs/current` trả `DriverJob`.
  - `POST /driver/jobs/{jobId}/accept|reject|arrived|picked-up|delivered`.
  - BE resolve `jobId` → entity gốc (ride/food/parcel) qua `DriverJob.type + refId`.
- **Rate limit** `POST /driver/location`: 30/min.
- **Thêm** `GET /ai/budget/usage` (admin).
- **Thêm** `GET /search/image/health`.
- **Thêm** `GET /ai-demo/als/recommend?userId=<amazon-uid>` (demo trang riêng).
- **Đổi** `/ai/recommendations/home` blend = L1 (0.4) + L3 content-based Qdrant (0.6). **KHÔNG dùng ALS**. Response thêm field `coldStart: bool` (v2.2.1) — cold start user trả 100% L1, FE đổi label hiển thị.

---

## 10. AI service v2 (Qdrant-based)

### 10.1. Chatbot RAG
1. Ingest FAQ → chunk 300–500 tokens (overlap 50) → embed `text-embedding-3-small` → upsert Qdrant `faq_chunks`.
2. Query → embed (cache Redis) → `qdrant.search(top_k=5)` → gpt-4o-mini với citations.
3. Tool calling: `getOrderStatus`, `getRideStatus`, `getProductInfo` → REST ngược BE.
4. Streaming SSE, first token < 800ms.
5. History: MySQL `ai_messages`. Session timeout 30'.
6. Feedback thumbs → `ai_feedback`.
7. Escalate → tạo conversation USER_SUPPORT trong `module-chat`.

**FastAPI**: `POST /chatbot/chat`, `POST /chatbot/chat/stream`, `POST /chatbot/ingest`, `POST /chatbot/feedback`, `GET /chatbot/health`.

### 10.2. Recommendation — REWRITE v2.2 (anchor + cold start fix v2.2.1)

```
- L1 Popularity (S30): MySQL aggregate cron 1h → Redis cache. Phục vụ home SuperApp.
- L3 Hybrid PRODUCTION (S30): content-based Qdrant `product_embeddings`
  + L1 popularity, blend [L1: 0.4, L3: 0.6]. Đây là endpoint chính
  `/ai/recommendations/home` cho SuperApp catalog.
- L2 ALS DEMO (S31): Amazon Reviews 50k×10k, train cron, MinIO model dump.
  Serve trên endpoint riêng `/ai-demo/als/recommend?userId=<amazon-uid>` +
  trang FE riêng `/ai-demo/als` (không xuất hiện trong nav user thường).
  README ghi rõ: "Demo capability ALS với public dataset; KHÔNG phục vụ
  catalog SuperApp vì mismatch dữ liệu user-item."
```

**L3 anchor strategy (v2.2.1)** — content-based cần vector neo (anchor):

```
- User CÓ history (≥ 3 lần view/buy trong 30d gần nhất):
    pseudo_user_vector = mean(product_embeddings của K=10 sản phẩm gần nhất,
                              weight theo recency exponential decay λ=0.1/day).
    Qdrant search top-N với vector này.
- COLD START (user mới HOẶC < 3 interaction):
    blend collapse → 100% L1 popularity. KHÔNG gọi Qdrant cho L3
    (tránh return ngẫu nhiên / mất chi phí).
- Anchor cache: Redis key `recommend:anchor:{userId}` TTL 30'.
  Invalidate khi user có interaction mới (event listener
  ProductViewedEvent / OrderCompletedEvent).

Blend production công thức:
  if cold_start:  score = popularity_score
  else:           score = 0.4 * popularity_score + 0.6 * content_score
```

Endpoint `/ai/recommendations/home` response phải có field `coldStart: bool` để FE biết hiển thị banner "Recommended for you" vs "Trending now".

Lý do: catalog SuperApp là seed riêng. Amazon embedding/userid không map về user/product SuperApp. Trộn ALS vào production blend cho ra recommendation không nghĩa lý.

Explain feature: blend weight + top contributing nearest-neighbors (cho L3).

### 10.3. Fraud (S32)
- Rule engine: >10 tx/phút, > 50M VND, IP country mismatch, device fingerprint mới, > 3 failed payments.
- ML: Isolation Forest trên `fraud_feature_logs`.
- Features: amount, time_since_last_tx, device_fp_hash, ip_country, num_failed_24h, user_age_days, avg_tx_30d, hour, weekday.
- Output: `{ decision, reasonCodes[] }`. Score raw KHÔNG expose.

### 10.4. Image search (S33)
- CLIP ViT-B-32 lazy-load AI service (~150MB).
- Event-driven: module-catalog publish `ProductImageUpdatedEvent` → AI consume → upsert Qdrant `image_embeddings`.
- Query: upload → CLIP encode → Qdrant top-20 → enrich từ MySQL.

### 10.5. Shared
- `LlmClient` interface Java, adapter OpenAI + mock test.
- `embedding_cache` Redis 7d → giảm cost 60–80%.
- `ai_budget:{date}` circuit breaker.

---

## 11. Module flow

(Nội dung chi tiết xem section 11 của plan gốc — giữ nguyên, chỉ thay đổi package names thành com/superapp/<module>)

### 11.1. Cross-module communication

| Cơ chế | Khi dùng | Annotation |
|---|---|---|
| Direct service call sync | `module-order.CheckoutService` gọi `module-promotion.VoucherService.validate()` | — |
| Same-tx event | Rất hiếm dùng (v2.2.1 không dùng) — chỉ khi nghiệp vụ thật sự cần atomic | `@EventListener` |
| **After-commit async event (DEFAULT)** | **Side-effect không được rollback caller (notification, search index, AI embed, payment downstream)** | **`@TransactionalEventListener(phase=AFTER_COMMIT) + @Async`** |
| REST httpx | `module-ai` → Python AI service | — |
| Redis pub/sub | Driver accept signal ↔ dispatch coordinator | — |

**Default cho domain event = `AFTER_COMMIT + @Async`**. Sync chỉ khi explicit cần (rất hiếm — audit critical).

### 11.2. Order state machine — owner: `module-order`

```
PENDING ──pay──→ CONFIRMED ──pack──→ PACKED ──ship──→ SHIPPING ──deliver──→ DELIVERED ──confirm──→ COMPLETED
   │                  │                  │                 │                      │
   └────────cancel────┴──────cancel──────┴────cancel───────┘                      │
                                                                                  └─── return ───→ RETURNED (qua module `module-returns`)
```
- CANCELLED chỉ từ PENDING/CONFIRMED/PACKED/SHIPPING.
- RETURNED chỉ từ DELIVERED/COMPLETED (qua `module-returns.ReturnService`).
- COMPLETED final → release tiền shop qua `module-wallet.WalletService.credit()`.

### 11.3–11.10. Chi tiết flow

(Tương tự section 11 gốc, chỉ thay module names)

---

## 12. Lộ trình 36 sprint

1 module → 1–2 sprint chuyên môn, không nhảy module.

### Phase 1 — Foundation (S1–S5)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 1 | common + infra | Repo + Docker Compose + Spring/React/FastAPI skeleton + Swagger + ErrorCode + ApiResponse + Idempotency | Compose xanh, health |
| 2 | `module-identity` | users, roles, permissions schema + Flyway V001 | Schema xanh, seed admin |
| 3 | `module-session` | register, login, OTP, refresh rotation | Đăng ký + login |
| 4 | `module-user` | profile, address, KYC, i18n | Profile + KYC |
| 5 | `module-identity` (RBAC) | `@PreAuthorize` + admin assign role | Admin grant role |

### Phase 2 — Catalog & Cart (S6–S9)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 6 | `module-catalog` p1 | Category, Shop, Product, SKU, images, FULLTEXT | List + FTS |
| 7 | `module-catalog` p2 | Q&A, favorites, detail page | Browse UI |
| 8 | `module-cart` | Cart (Redis + MySQL), items, saved-for-later | Cart UI |
| 9 | `module-cart` + `module-promotion` stub | **VoucherService.preview()** minimal — SELECT + discount calc | Cart + voucher |

### Phase 3 — Order, Payment, Returns (S10–S13)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 10 | `module-order` p1 | Checkout + place-order + stock optimistic | Place order |
| 11 | `module-order` p2 | History, shipment, invoice, cancel | Order list |
| 12 | `module-payment` | VNPay sandbox: charge, webhook, refund | Pay → CONFIRMED |
| 13 | `module-returns` | Dispute, return flow | Return E2E |

### Phase 4 — Community (S14–S17)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 14 | `module-review` | Review CRUD, helpful, report | Review + filter |
| 15 | `module-chat` p1 | Conversation, messages REST | Chat |
| 16 | `module-chat` p2 | WS STOMP, realtime | Realtime |
| 17 | `module-notification` | In-app, preferences, DND | Push |

### Phase 5 — AI Chatbot (S18–S20)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 18 | `module-ai` p1 | FastAPI + Qdrant + FAQ ingest | FAQ answers |
| 19 | `module-ai` p2 | gpt-4o-mini + SSE streaming | Stream |
| 20 | `module-ai` p3 | Tool-calling + escalate | Tool-call |

> **MVP milestone S20**: register → buy → review → chat → bot.

### Phase 6 — Mobility (S21–S26)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 21 | `module-driver` p1 | Onboard, vehicle, location WS, GEOADD | Driver online |
| 22 | `module-driver` p2 **HIGH RISK** | DriverJob + DispatchService + retry loop | Dispatch IT |
| 23 | `module-ride` p1 | Estimate + book + dispatch | Book + dispatch |
| 24 | `module-ride` p2 | Rate, tip, multi-stop | Ride E2E |
| 25 | `module-food` p1 | Restaurant, menu, food order | Order food |
| 26 | `module-food` p2 | Dispatch + tracking + group + parcel | Group food |

### Phase 7 — Finance & Merchant (S27–S29)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 27 | `module-merchant` | Dashboard + bulk import + payout | Merchant payout |
| 28 | `module-wallet` p1 | Topup, withdraw, double-entry | Topup/withdraw |
| 29 | `module-wallet` p2 + `module-promotion` **HIGH RISK** | Wallet transfer + 2FA; Voucher claim + flash sale + loyalty | Flash sale |

### Phase 8 — Advanced AI (S30–S33)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 30 | `module-ai` recommend | L1+L3 hybrid + feedback | `/ai/recommendations/home` |
| 31 | `module-ai` L2 demo | ALS Amazon + FE page | `/ai-demo/als` |
| 32 | `module-ai` fraud | Rule + Isolation Forest | Fraud REVIEW_2FA |
| 33 | `module-ai` image | CLIP + Qdrant `image_embeddings` | Image search |

### Phase 9 — Admin & Polish (S34–S36)

| S | Module | Nội dung | Demo |
|---|---|---|---|
| 34 | `module-admin` | Dashboard + moderation + **read-only query layer** | Admin panel |
| 35 | `module-search` | FTS + suggest + trending | Search polish |
| 36 | observability | Prometheus + Grafana + k6 + OWASP audit | Portfolio-ready |

**Buffer cắt nếu chậm**: ALS demo → image search → group food → multi-stop → wallet QR → loyalty.

---

## 13. Testing strategy

### 13.1. Target
- **Unit** ~50% service: Mockito + JUnit 5.
- **Integration** 15 critical flow: `@SpringBootTest` + Testcontainers.
- **Contract**: Spring REST Docs.
- **E2E**: Postman + newman.
- **Load**: k6 S36 — 100 concurrent.
- **FE**: Smoke Playwright 3 flow.

### 13.2. Critical integration flows
1. Register → OTP → login → JWT.
2. Browse → cart → checkout COD → cancel → stock restore.
3. Checkout online → VNPay webhook → CONFIRMED → COMPLETED → wallet credit.
4. Voucher same user 2× → 200; cross-user single-use → 409.
5. Webhook replay 2× → DB UNIQUE chặn.
6. Ride book → dispatch → driver accept → complete → rating.
7. Food order → dispatch → accept → delivered.
8. Wallet topup → withdraw > limit → 2FA → success.
9. Flash sale 10 × 50 concurrent → 10 success (Redis source).
10. Chatbot ingest → query → SSE → tool-call → feedback.
11. Recommend L1+L3 → feedback → ranking.
12. Fraud rule → checkout preview REVIEW_2FA.
13. Image search → top-K Qdrant.
14. Admin ban → block + admin list.
15. KYC submit → admin approve → noti push.

### 13.3. Conventions
- `<Class>Test.java` unit, `<Class>IT.java` integration.
- `AbstractIntegrationTest` Testcontainers config.

---

## 14. CI/CD pipeline

### 14.1. `.github/workflows/ci-cd.yml`
```yaml
on: [push, pull_request]
jobs:
  backend:
    steps:
      - checkout, setup-java 21, cache gradle
      - ./gradlew verify (unit + IT)
      - ./gradlew spotbugsMain
      - ./gradlew dependencyCheckAnalyze
      - upload coverage
  frontend:
    steps:
      - npm ci, lint, typecheck, build
  ai:
    steps:
      - pip install, ruff, pytest
  e2e:
    needs: [backend, frontend, ai]
    steps:
      - docker compose up
      - newman run postman/SuperApp.postman_collection.json
  build-images:
    if: github.ref == 'refs/heads/main'
    steps:
      - docker buildx build + push
```

---

## 15. Migration & schema versioning

### 15.1. Flyway file naming (1 file/module)

```
V001__init_identity.sql        — users, roles, permissions, etc.
V002__init_session.sql         — refresh_tokens, sessions, otp, etc.
V003__init_user.sql            — addresses, kyc, privacy, etc.
V004__init_catalog.sql         — categories, shops, products, etc.
V005__init_cart.sql            — carts, items
V006__init_order.sql           — orders, items, history, etc.
V007__init_returns.sql         — disputes, returns
V008__init_merchant.sql        — merchants, payouts
V009__init_driver.sql          — drivers, vehicles, jobs (PARTITION)
V010__init_ride.sql            — rides, stops, ratings
V011__init_food.sql            — restaurants, menus, orders
V012__init_payment.sql         — payments, webhooks, retries
V013__init_wallet.sql          — wallets, transactions (double-entry)
V014__init_promotion.sql       — vouchers, flash_sales, loyalty
V015__init_review.sql          — reviews, replies, reports
V016__init_chat.sql            — conversations, messages
V017__init_notification.sql    — notifications, preferences
V018__init_search.sql          — search_history, trending
V019__init_ai.sql              — ai_sessions, fraud_alerts
V020__init_admin.sql           — admin_settings, audit_logs
V021__fulltext_indexes.sql     — FULLTEXT WITH PARSER ngram
V022__seed_permissions.sql     — RBAC bootstrap
V023__seed_admin_user.sql      — admin@superapp.local
```

### 15.2. Rule
- **KHÔNG** `hibernate.ddl-auto=update`. Tắt.
- 1 PR thêm cột = 1 file Flyway mới.
- Rollback bằng forward migration.

---

## 16. Critical files

### Backend (paths from each `module-*/src/main/java/com/superapp/`)
- `SupperAppApplication.java`
- `common/config/` — 10 config files
- `common/security/` — auth + permission
- `common/exception/`, `common/dto/`, `common/audit/`, `common/util/`
- 20 module folder: `<module>/`
  - controller/, service/, repository/, entity/, dto/, event/, api/
- `module-admin/query/*ReadRepository`
- `src/main/resources/db/migration/V001..V023.sql`

### Frontend
- `superapp-web/package.json`, `vite.config.ts`, `tsconfig.json`
- `src/App.tsx`, `src/router.tsx`
- `src/api/` — axios, SSE, WS
- `src/features/` — 20 feature modules
- `src/pages/ai-demo/als/` — demo page
- `src/i18n/` — vi, en

### AI
- `superapp-ai/pyproject.toml`
- `app/main.py`
- `app/chatbot/`, `recommend/`, `fraud/`, `image_search/`, `shared/`

### Infra
- Docker Compose, Dockerfile
- `infrastructure/` — mysql, qdrant, nginx, monitoring
- `.github/workflows/ci-cd.yml`

---

## 17. Verification per phase

### After S5
- [ ] Register → OTP → login → JWT
- [ ] Admin assign role → FORBIDDEN if lacking permission

### After S13
- [ ] FTS search
- [ ] Place order → cancel → stock restore
- [ ] VNPay webhook → CONFIRMED

### After S20 (MVP)
- [ ] Chatbot FAQ ingest → SSE stream
- [ ] Tool-call → chat escalate

### After S26
- [ ] Driver online → GEOSEARCH
- [ ] Book ride → dispatch → driver accept → tracking
- [ ] Food order → dispatch → completed

### After S36
- [ ] `./gradlew verify` xanh
- [ ] k6 100 concurrent: p95 < 300ms
- [ ] OWASP audit
- [ ] Grafana 6 dashboard

---

## 18. Lưu ý quan trọng

### Architecture
- **Modular Monolith 20 module Gradle** — 1 module = 1 bounded context. Inject `*Service` qua interface.
- **Event default**: `@TransactionalEventListener(AFTER_COMMIT) + @Async`.
- **4 datastore**: MySQL, Redis, Qdrant, MinIO.
- **Admin read exception**: `module-admin/query/*ReadRepository` SELECT cross-module.

### Dispatch
- `DriverJob` + `DispatchService` → `module-driver`.
- Ride/Food/Parcel consumer chỉ gọi `requestJob(type, refId, ...)`.
- `CompletableFuture` in-memory: **single-instance only**.

### AI
- Recommend L2 ALS: **demo trang riêng**, NOT production blend.
- Production: L1 (0.4) + L3 Qdrant (0.6).
- KHÔNG expose fraud score raw.

### Stock
- Thường: MySQL `@Version` source.
- Flash: Redis DECR source **TRONG flash window only**.

### Security
- JWT HS256 1h + refresh 7d.
- `@PreAuthorize` + `CustomPermissionEvaluator`.
- CSP whitelist cụ thể (Goong, MinIO, inline style).

---

## 19. Summary

| Số | v2.1 | v2.2 | v2.2.1 |
|---|---|---|---|
| Timeline | 26 sprint | 36 sprint | **36 sprint (refined)** |
| Module | 17 | 20 | 20 |
| Build system | — | Spring Boot monolith | **Gradle multi-module** |
| Dispatch owner | ride (vague) | ride + driver | **module-driver** |
| Event semantics | unclear | — | **`@TransactionalEventListener(AFTER_COMMIT) + @Async` default** |
| Recommend L2 | Amazon blend | demo only | **demo only + anchor strategy** |
| Admin cross-module | "via *Service" | — | **`module-admin/query/*ReadRepository`** |
| CSP | — | `'self'` | **whitelist cụ thể** |

---

**Last Updated:** May 24, 2026  
**Status:** Restructured for Gradle Multi-Module Project ✅  
**Next**: Start S1 — Foundation Phase


