# 02 — Backend Skeleton (`superapp-backend`)

> Cây thư mục đầy đủ của repo backend, layered structure 1 service mẫu, **bảng 30 service** chi tiết, pattern dùng chung.

---

## 1. Cây thư mục root

```
superapp-backend/
├─ README.md
├─ CONTRIBUTING.md
├─ LICENSE
├─ .editorconfig
├─ .gitignore
├─ .gitattributes
├─ .git-hooks/
│  └─ pre-commit                       (Spotless check)
│
├─ build.gradle.kts                    (root: Spotless, SonarQube, Spring BOM)
├─ settings.gradle.kts                 (include "services:*", "shared-libs:*", "gateways:*")
├─ gradle.properties                   (org.gradle.jvmargs, parallel, daemon)
├─ gradlew, gradlew.bat
├─ gradle/
│  ├─ libs.versions.toml               (version catalog — single source of truth)
│  └─ wrapper/
│
├─ services/                           ⭐ 30 microservice
│  ├─ iam-service/
│  ├─ kyc-service/
│  ├─ wallet-service/
│  ├─ ledger-service/
│  ├─ payment-service/
│  ├─ card-service/
│  ├─ bank-link-service/
│  ├─ settlement-service/
│  ├─ reconciliation-service/
│  ├─ risk-service/
│  ├─ catalog-service/
│  ├─ inventory-service/
│  ├─ cart-service/
│  ├─ order-mp-service/
│  ├─ pricing-mp-service/
│  ├─ search-service/
│  ├─ review-service/
│  ├─ promotion-service/
│  ├─ seller-service/
│  ├─ driver-service/
│  ├─ restaurant-service/
│  ├─ trip-service/
│  ├─ dispatch-service/                (Go)
│  ├─ pricing-fare-service/
│  ├─ geo-service/
│  ├─ location-stream-service/         (Go)
│  ├─ tracking-service/                (Go)
│  ├─ loyalty-service/
│  ├─ notification-service/
│  ├─ referral-service/
│  ├─ support-service/
│  ├─ cdp-service/
│  └─ recommendation-service/          (Python — sau Phase 4)
│
├─ shared-libs/                        ⭐ thư viện chung
│  ├─ common/
│  ├─ events/
│  ├─ web/
│  ├─ security/
│  ├─ observability/
│  ├─ test/
│  └─ docs-template/                   (SERVICE_README_TEMPLATE.md, ADR template)
│
├─ gateways/                           ⭐ 4 API gateway tách theo client
│  ├─ api-gateway-customer/
│  ├─ api-gateway-driver/
│  ├─ api-gateway-merchant/
│  └─ api-gateway-admin/
│
├─ tools/                              (build tools, codegen)
│  ├─ proto-gen/                       (Gradle plugin tự gen từ .proto)
│  ├─ openapi-bundle/                  (gộp 30 spec → 1 bundle)
│  └─ migration-runner/                (Flyway CLI wrapper cho prod)
│
├─ docker/                             (base images dùng chung)
│  └─ Dockerfile.base-java17           (jre slim + tools)
│
├─ .github/
│  └─ workflows/
│     ├─ pr.yml
│     ├─ main.yml
│     ├─ release.yml
│     ├─ nightly-integration.yml
│     └─ codeql.yml
│
└─ docs/                               (link tới docs chính — thường là symlink hoặc README pointer)
```

> Tổng số module Gradle: 30 service + 6 shared-libs + 4 gateways + 3 tools = **43 module**.

---

## 2. Layered structure 1 service mẫu (`wallet-service`)

```
services/wallet-service/
├─ README.md                                    (purpose, port, deps, runbook)
├─ build.gradle.kts                             (Spring Boot, deps từ libs.versions.toml)
├─ Dockerfile                                   (multi-stage, layered, distroless)
├─ helm/                                        (chart riêng nếu cần override generic)
│  └─ wallet-service/
│     ├─ Chart.yaml
│     ├─ values.yaml
│     └─ templates/
│
├─ src/main/java/vn/superapp/fintech/wallet/
│  ├─ WalletApplication.java                    (entry point — @SpringBootApplication)
│  │
│  ├─ api/                                      (delivery layer — vào)
│  │  ├─ rest/
│  │  │  ├─ WalletController.java               (REST endpoint /v1/wallet/*)
│  │  │  ├─ TransferController.java
│  │  │  └─ TopupController.java
│  │  ├─ grpc/
│  │  │  └─ WalletGrpcService.java              (gRPC service-to-service)
│  │  ├─ dto/
│  │  │  ├─ TransferRequest.java                (record)
│  │  │  ├─ TransferResponse.java
│  │  │  └─ BalanceResponse.java
│  │  └─ mapper/                                (DTO ↔ domain — MapStruct)
│  │
│  ├─ domain/                                   (business core — không phụ thuộc framework)
│  │  ├─ model/
│  │  │  ├─ Wallet.java
│  │  │  ├─ Balance.java                        (value object)
│  │  │  └─ TransferIntent.java
│  │  ├─ service/
│  │  │  ├─ TransferService.java                (business logic chuyển khoản)
│  │  │  └─ LimitService.java
│  │  ├─ event/
│  │  │  ├─ WalletDebitedEvent.java
│  │  │  └─ WalletCreditedEvent.java
│  │  ├─ port/                                  (port interfaces — Hexagonal)
│  │  │  ├─ LedgerPort.java                     (gọi ledger-service)
│  │  │  ├─ RiskPort.java                       (gọi risk-service)
│  │  │  └─ NotificationPort.java
│  │  └─ exception/
│  │     ├─ InsufficientBalanceException.java
│  │     └─ PinLockedException.java
│  │
│  ├─ application/                              (use case orchestrator)
│  │  ├─ TransferUseCase.java                   (saga / orchestration)
│  │  ├─ TopupUseCase.java
│  │  └─ saga/
│  │     └─ TransferSagaSteps.java
│  │
│  ├─ infrastructure/                           (adapter ngoài)
│  │  ├─ persistence/
│  │  │  ├─ jpa/
│  │  │  │  ├─ WalletEntity.java                (JPA mapping)
│  │  │  │  ├─ WalletRepository.java            (Spring Data)
│  │  │  │  └─ JpaWalletRepositoryAdapter.java  (implement domain port)
│  │  │  └─ redis/
│  │  │     └─ BalanceCacheAdapter.java
│  │  ├─ messaging/
│  │  │  ├─ kafka/
│  │  │  │  ├─ WalletEventPublisher.java
│  │  │  │  └─ KycLevelChangedListener.java
│  │  │  └─ outbox/
│  │  │     ├─ OutboxRecord.java
│  │  │     └─ OutboxPublisher.java             (cron scan + publish Kafka)
│  │  └─ client/                                (gọi service ngoài qua gRPC/REST)
│  │     ├─ LedgerGrpcClient.java               (implement LedgerPort)
│  │     ├─ RiskGrpcClient.java
│  │     └─ NotificationKafkaClient.java
│  │
│  └─ config/
│     ├─ SecurityConfig.java                    (JWT validator, scope)
│     ├─ KafkaConfig.java
│     ├─ JpaConfig.java
│     ├─ RedisConfig.java
│     ├─ GrpcConfig.java
│     └─ OpenApiConfig.java
│
├─ src/main/resources/
│  ├─ application.yml                           (default config)
│  ├─ application-local.yml                     (dev local)
│  ├─ application-staging.yml
│  ├─ application-prod.yml
│  ├─ db/migration/                             (Flyway)
│  │  ├─ V001__init_wallet_schema.sql
│  │  ├─ V002__add_wallet_pin.sql
│  │  └─ V003__add_outbox_table.sql
│  ├─ openapi/
│  │  └─ spec.yaml                              (OpenAPI 3 spec-first)
│  ├─ proto/                                    (symlink shared-libs/events/proto)
│  └─ logback-spring.xml                        (structured JSON logging)
│
├─ src/test/java/vn/superapp/fintech/wallet/
│  ├─ TransferUseCaseTest.java                  (unit, no IO)
│  ├─ WalletControllerIT.java                   (Testcontainers Postgres + Redis)
│  ├─ TransferSagaIT.java
│  └─ fixtures/
│     └─ WalletTestFixtures.java
│
├─ src/test/resources/
│  └─ application-test.yml
│
└─ docs/
   ├─ runbook.md                                (alert handling)
   └─ architecture.md                           (service-specific)
```

---

## 3. Tại sao Hexagonal (Ports & Adapters)?

```mermaid
flowchart LR
    REST[REST API<br/>WalletController] --> UC[TransferUseCase]
    GRPC[gRPC<br/>WalletGrpcService] --> UC
    UC --> DOM[Domain Service<br/>TransferService]
    DOM --> PORT_L[LedgerPort<br/>interface]
    DOM --> PORT_R[RiskPort]
    PORT_L --> LGRPC[LedgerGrpcClient<br/>adapter]
    PORT_R --> RGRPC[RiskGrpcClient<br/>adapter]
    DOM --> REPO_P[WalletRepository<br/>port]
    REPO_P --> JPA[JpaWalletRepositoryAdapter]
    JPA --> DB[(Postgres)]
```

**Lợi ích:**
- **Domain không biết Spring/JPA/Kafka** — đổi tech không phải đụng domain.
- **Test dễ:** mock port thay vì mock framework.
- **PR đọc dễ:** xem layer nào có bug ngay.

**Tradeoff:**
- Nhiều file + ánh xạ DTO ↔ domain ↔ entity → verbose.
- Junior cần luyện 1–2 tuần để quen.

---

## 4. Bảng 30 service chi tiết

| # | Service | Lang | Domain | Package base | Port | DB | Kafka Group |
|---|---|---|---|---|---|---|---|
| 1 | iam-service | Java | Cross | vn.superapp.iam | 8101 | postgres `sa_iam` | iam-service.* |
| 2 | kyc-service | Java | Cross/FT | vn.superapp.iam.kyc | 8102 | postgres `sa_kyc` + S3 | kyc-service.* |
| 3 | wallet-service | Java | FinTech | vn.superapp.fintech.wallet | 8201 | postgres `sa_wallet` + Redis | wallet-service.* |
| 4 | ledger-service | Java | FinTech | vn.superapp.fintech.ledger | 8202 | postgres `sa_ledger` (partition) | ledger-service.* |
| 5 | payment-service | Java | FinTech | vn.superapp.fintech.payment | 8203 | postgres `sa_payment` + Redis | payment-service.* |
| 6 | card-service | Java | FinTech (PCI) | vn.superapp.fintech.card | 8204 | postgres `sa_card` (isolated) | card-service.* |
| 7 | bank-link-service | Java | FinTech | vn.superapp.fintech.banklink | 8205 | postgres `sa_banklink` | bank-link-service.* |
| 8 | settlement-service | Java | FinTech | vn.superapp.fintech.settlement | 8206 | postgres `sa_settlement` | settlement-service.* |
| 9 | reconciliation-service | Java | FinTech | vn.superapp.fintech.recon | 8207 | postgres `sa_recon` + S3 | reconciliation-service.* |
| 10 | risk-service | Java/Python | FinTech | vn.superapp.fintech.risk | 8208 | postgres `sa_risk` + Redis | risk-service.* |
| 11 | catalog-service | Java | Marketplace | vn.superapp.mp.catalog | 8301 | MongoDB `sa_catalog` + ES | catalog-service.* |
| 12 | inventory-service | Java | Marketplace | vn.superapp.mp.inventory | 8302 | postgres `sa_inventory` + Redis | inventory-service.* |
| 13 | cart-service | Java | Marketplace | vn.superapp.mp.cart | 8303 | Redis + postgres `sa_cart` | cart-service.* |
| 14 | order-mp-service | Java | Marketplace | vn.superapp.mp.order | 8304 | postgres `sa_order_mp` | order-mp-service.* |
| 15 | pricing-mp-service | Java | Marketplace | vn.superapp.mp.pricing | 8305 | postgres `sa_pricing_mp` + Redis | pricing-mp-service.* |
| 16 | search-service | Java | Marketplace | vn.superapp.mp.search | 8306 | Elasticsearch | search-service.* |
| 17 | review-service | Java | Marketplace | vn.superapp.mp.review | 8307 | postgres `sa_review` | review-service.* |
| 18 | promotion-service | Java | MP/Cross | vn.superapp.cross.promotion | 8308 | postgres `sa_promo` + Redis | promotion-service.* |
| 19 | seller-service | Java | Marketplace | vn.superapp.mp.seller | 8309 | postgres `sa_seller` | seller-service.* |
| 20 | driver-service | Java | Delivery | vn.superapp.dl.driver | 8401 | postgres `sa_driver` + Redis | driver-service.* |
| 21 | restaurant-service | Java | Delivery | vn.superapp.dl.restaurant | 8402 | postgres `sa_restaurant` | restaurant-service.* |
| 22 | trip-service | Java | Delivery | vn.superapp.dl.trip | 8403 | postgres `sa_trip` (partition) | trip-service.* |
| 23 | **dispatch-service** | **Go** | Delivery | (Go) `superapp.vn/dispatch` | 8404 | Redis GEO + Kafka | dispatch-service.* |
| 24 | pricing-fare-service | Java | Delivery | vn.superapp.dl.pricing | 8405 | postgres `sa_fare` + Redis | pricing-fare-service.* |
| 25 | geo-service | Java | Delivery | vn.superapp.dl.geo | 8406 | postgres + Redis | geo-service.* |
| 26 | **location-stream-service** | **Go** | Delivery | (Go) `superapp.vn/locstream` | 8407 | Cassandra + Kafka | location-stream-service.* |
| 27 | **tracking-service** | **Go** | Delivery | (Go) `superapp.vn/tracking` | 8408 (HTTP) + 8409 (WS) | Redis pub/sub | tracking-service.* |
| 28 | loyalty-service | Java | Cross | vn.superapp.cross.loyalty | 8501 | postgres `sa_loyalty` (partition) + Redis | loyalty-service.* |
| 29 | notification-service | Java | Cross | vn.superapp.cross.notify | 8502 | postgres `sa_notify` (partition 30d) + Redis | notification-service.* |
| 30 | referral-service | Java | Cross | vn.superapp.cross.referral | 8503 | postgres `sa_referral` | referral-service.* |
| 31 | support-service | Java | Cross | vn.superapp.cross.support | 8504 | postgres `sa_support` + ES | support-service.* |
| 32 | cdp-service | Java | Cross | vn.superapp.cross.cdp | 8505 | postgres + ClickHouse | cdp-service.* |
| 33 | recommendation-service | Python | Cross | (Phase 4+) | 8506 | Feature Store + ClickHouse | rec-service.* |

> Port range: 8100 (IAM) / 8200 (FinTech) / 8300 (MP) / 8400 (DL) / 8500 (Cross). Mỗi service +1 từ base. Management port = base + 9000 (vd 17201 cho actuator wallet).

> Số > 30 vì có 2 service trong "Cross" được liệt phụ. Phase 1 chỉ cần 6 service đầu.

---

## 5. 4 API Gateway

Tại sao tách 4? **Vì 4 client có security profile + rate limit + scope JWT khác nhau**:

| Gateway | Client | Subdomain | Đặc thù |
|---|---|---|---|
| `api-gateway-customer` | Customer Mobile | `api.superapp.vn` | Rate limit user, public auth |
| `api-gateway-driver` | Driver Mobile | `driver-api.superapp.vn` | Cần WS upgrade, push offer |
| `api-gateway-merchant` | Merchant Web + Mobile | `merchant-api.superapp.vn` | Higher rate limit, KYB scope |
| `api-gateway-admin` | Admin Web | `admin-api.superapp.vn` | IP allowlist + mTLS + force MFA |

Mỗi gateway:
- Authenticate JWT (qua iam-service introspect cache 30s)
- Rate limit (Bucket4j hoặc Redis)
- Route /v1/* → microservice (qua service discovery hoặc K8s DNS)
- Header transform (`X-User-Id` injection từ JWT)
- Circuit breaker (Resilience4j)
- Distributed tracing propagation

Spring Cloud Gateway YAML config style.

---

## 6. Pattern dùng chung — cấu hình mặc định

### 6.1 Hexagonal (đã giải thích §3)

### 6.2 Outbox Pattern (event publish reliable)

```mermaid
sequenceDiagram
    participant UC as Use Case
    participant DB as Postgres
    participant OB as outbox table
    participant W as Outbox Worker
    participant K as Kafka

    UC->>DB: INSERT order
    UC->>OB: INSERT outbox_event (same TX)
    UC-->>UC: TX commit
    
    loop Cron 1s
        W->>OB: SELECT unsent LIMIT 100
        W->>K: publish events
        W->>OB: UPDATE sent=true
    end
```

Đảm bảo: business write thành công ↔ event được publish. Không có nguy cơ "event mất khi crash".

### 6.3 Idempotency Interceptor

`shared-libs/web/IdempotencyInterceptor.java`:
- Đọc header `Idempotency-Key`.
- Redis `SET NX EX 86400` key = `<user_id>:<endpoint>:<key>`.
- Nếu đã có → return cached response.
- Nếu mới → proceed, lưu response sau khi xử lý xong.

Endpoint dùng bằng annotation:
```java
@PostMapping("/transfers")
@RequireIdempotency
public ResponseEntity<TransferResponse> transfer(...) { ... }
```

### 6.4 Saga (Orchestration)

`shared-libs/common/saga/SagaOrchestrator.java`:
- API: `addStep(action, compensation)` rồi `execute()`.
- Step fail → chạy compensation các step đã làm (reverse order).
- State lưu trong Postgres `saga_state` → có thể resume khi service restart.

### 6.5 CQRS Lite (Read model)

Service write Postgres → publish event → consumer build read model (Redis cache / Elasticsearch projection).

Vd:
- `wallet-service` write `journal_entries` (Postgres).
- Consumer `balance-projector` cập nhật `wallet_balance_cache` (Redis).
- Read `/v1/wallet/balance` đọc Redis (1ms) thay vì sum journal_entries (vài chục ms).

### 6.6 Distributed Tracing

`shared-libs/observability/TracingConfig.java`:
- OpenTelemetry SDK auto-instrument.
- Propagate W3C trace context qua HTTP + gRPC + Kafka header.
- Exporter → OTEL Collector → Tempo.

---

## 7. Cấu hình mặc định Spring Boot 3

`build.gradle.kts` mỗi service (mô tả):

- Java 17 toolchain
- Spring Boot 3.2.x BOM
- Spring Cloud 2023.x BOM
- Dependencies chuẩn:
  - `spring-boot-starter-web` (hoặc `webflux` cho real-time service)
  - `spring-boot-starter-data-jpa`
  - `spring-boot-starter-data-redis`
  - `spring-boot-starter-security` + `spring-boot-starter-oauth2-resource-server`
  - `spring-kafka`
  - `org.flywaydb:flyway-core` + `flyway-database-postgresql`
  - `io.grpc:grpc-netty-shaded` + `net.devh:grpc-spring-boot-starter`
  - `io.micrometer:micrometer-registry-prometheus`
  - `io.opentelemetry:opentelemetry-sdk` + autoconfigure
  - `io.github.resilience4j:resilience4j-spring-boot3`
  - `org.springdoc:springdoc-openapi-starter-webmvc-ui`
- Test:
  - `spring-boot-starter-test`
  - `org.testcontainers:postgresql / redis / kafka`
  - `io.rest-assured:rest-assured`
- Plugin:
  - `org.springframework.boot`
  - `io.spring.dependency-management`
  - `com.diffplug.spotless`
  - `org.sonarqube`
  - `jacoco`
  - `com.google.protobuf` (proto gen)

`libs.versions.toml` lưu tất cả version → đổi 1 chỗ.

---

## 8. Mapping Service ↔ Entity ↔ API

| Service | Entity sở hữu | API chính |
|---|---|---|
| iam-service | users, sessions, devices, addresses, roles | /v1/auth/*, /v1/users/me/* |
| kyc-service | kyc_records | /v1/kyc/* |
| wallet-service | wallet_pins, wallet_limits, balance_snapshots | /v1/wallet/* |
| ledger-service | accounts, journal_entries, transactions | (gRPC internal) |
| payment-service | payment_intents, topups, withdrawals, transfers, refunds | /v1/wallet/topup/*, transfers, withdraws |
| card-service | card_tokens | /v1/cards/* |
| bank-link-service | bank_account_links | /v1/bank-accounts/* |
| settlement-service | settlement_batches, settlement_items | /v1/admin/settlement/* |
| reconciliation-service | reconciliation_records | /v1/admin/reconciliation/* |
| risk-service | fraud_rules, fraud_cases | /v1/admin/fraud/* + gRPC ScoreTransaction |
| catalog-service | categories, brands, products, product_variants, product_images | /v1/catalog/*, /v1/seller/products/* |
| inventory-service | warehouses, inventories, inventory_reservations | /v1/seller/inventories/* |
| cart-service | carts, cart_items | /v1/carts/me/* |
| order-mp-service | orders, order_items, order_status_history, return_requests, return_items | /v1/orders/*, /v1/seller/orders/* |
| pricing-mp-service | (cấu hình, không entity riêng) | (gRPC FinalQuote) |
| search-service | (Elasticsearch index) | /v1/search/* |
| review-service | reviews, qna | /v1/catalog/products/{id}/reviews, qna |
| promotion-service | vouchers, voucher_redemptions, flash_sales | /v1/vouchers/* |
| seller-service | sellers, seller_kyb | /v1/sellers/*, /v1/admin/sellers/* |
| driver-service | drivers, driver_documents, vehicles | /v1/driver/*, /v1/admin/delivery/drivers/* |
| restaurant-service | restaurants, restaurant_menus, menu_items, restaurant_hours | /v1/delivery/food/restaurants, /v1/restaurant/me/* |
| trip-service | food_orders, ride_trips, parcel_deliveries, dispatch_assignments | /v1/delivery/food/orders, ride, parcel |
| dispatch-service | dispatch_offers | (gRPC FindCandidates, OfferDriver) |
| pricing-fare-service | zones, surge_configs, fare_configs | /v1/admin/delivery/surge, fare-configs |
| geo-service | (cache routing) | (gRPC GetEta, GetRoute, Geocode) |
| location-stream-service | driver_locations (Cassandra) | POST /v1/driver/locations |
| tracking-service | (Redis pub/sub) | WS /v1/ws/delivery/tracking/{tripId} |
| loyalty-service | loyalty_accounts, loyalty_transactions, membership_tiers | /v1/loyalty/* |
| notification-service | notifications, notification_templates, notification_preferences | /v1/notifications/* |
| referral-service | referrals, referral_codes | /v1/referrals/* |
| support-service | support_tickets, support_messages | /v1/support/*, WS /v1/ws/support |
| cdp-service | (event aggregation) | /v1/me/personalization/* |
| recommendation-service | (model + feature store) | (gRPC GetRecommendations) — Phase 4 |

---

## 9. Service tier (priority + SLO)

| Tier | Service | SLO | Khi down ai chịu |
|---|---|---|---|
| **P0** | wallet, ledger, payment, iam, api-gateway | 99.95% | Toàn dự án — incident |
| **P1** | order-mp, trip, dispatch, kyc | 99.9% | Domain owner |
| **P2** | catalog, inventory, search, loyalty | 99.5% | UX impact |
| **P3** | review, recommendation, cdp, notification | 99.0% | Best effort |

Test coverage threshold:
- P0: ≥ 80%
- P1: ≥ 70%
- P2/P3: ≥ 60%

---

## 10. Anti-patterns backend

- 🚧 **Domain phụ thuộc Spring annotation** (`@Entity` trong domain class) → đổi DB phải refactor domain. Tách entity (infrastructure) vs domain model.
- 🚧 **Saga không có outbox** → event publish có thể fail sau khi commit DB.
- 🚧 **Không có Idempotency cho POST tiền** → user double-click trừ 2 lần.
- 🚧 **DB chia chung mọi service** → schema lock contention, không scale riêng được.
- 🚧 **Service gọi DB của service khác** → coupling, refactor hỏng.
- 🚧 **Sync chain dài 5 service** cho 1 request → cascading failure khi 1 service xuống. Async qua Kafka khi không cần realtime.
- 🚧 **Lib version drift** giữa các service (Spring 2.7 / 3.0 / 3.2) → ops nightmare. Bắt buộc `libs.versions.toml` root.
- 🚧 **Logback config riêng từng service** → không đồng nhất log format. Một config chuẩn trong `shared-libs/observability`.
- 🚧 **OpenAPI spec out-of-sync với code** → mobile sai schema. CI bắt buộc check.
- 🚧 **Test sử dụng H2 thay vì Postgres** → dialect khác, pass test fail prod. Dùng Testcontainers.

---

## 11. Checkpoint

1. SuperApp có bao nhiêu Java service? Bao nhiêu Go service? Vì sao chọn Go cho 3 service đó?
2. Tên Java package base cho `loyalty-service` là gì?
3. Service nào dùng MongoDB? Vì sao không Postgres?
4. Outbox pattern giải quyết vấn đề gì?
5. Vì sao tách 4 API gateway thay vì 1?

**Mini-exercise:** Vẽ flow xử lý 1 request `POST /v1/wallet/transfers` qua các layer hexagonal — từ Controller → UseCase → Domain → Adapter → DB + Kafka.

---

➡️ **Tiếp theo:** [`07-shared-libs.md`](./07-shared-libs.md) — các thư viện chung dùng cho mọi service.
