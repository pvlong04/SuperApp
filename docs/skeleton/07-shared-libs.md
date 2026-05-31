# 07 — Shared Libraries

> Các thư viện dùng chung giữa các service / app. Mục tiêu: **viết 1 lần, reuse khắp nơi**. Đụng phải cập nhật song song = drift.

---

## 1. Backend shared-libs (`superapp-backend/shared-libs/`)

```
shared-libs/
├─ common/                  (utils, exception, idempotency, audit)
├─ events/                  (Kafka schemas, Avro/Protobuf)
├─ web/                     (Spring filter, GlobalExceptionHandler, OpenAPI customizer)
├─ security/                (JWT validator, scope annotation, mTLS)
├─ observability/           (OTEL config, log sanitizer, metric naming)
├─ test/                    (Testcontainers fixtures, assertions)
└─ docs-template/           (SERVICE_README_TEMPLATE.md, ADR template)
```

### 1.1 `common/`

| File | Trách nhiệm |
|---|---|
| `Result<T, E>` | Kiểu trả về thay cho exception checked |
| `BusinessException` | Base + map sang error code |
| `IdempotencyKey` | Value object validate header |
| `IdempotencyService` | Redis-backed dedup logic |
| `AuditLogger` | Helper log audit immutable cho admin action |
| `Sanitizer` | Mask PII trước khi log (CCCD, PAN, OTP, password) |
| `RetryPolicy` | Wrapper Resilience4j retry với jitter |
| `Clock` | Inject để test deterministic time |

### 1.2 `events/`

```
events/
├─ src/main/proto/
│  ├─ vn/superapp/wallet/v1/
│  │  ├─ wallet_events.proto
│  │  └─ wallet_service.proto              (gRPC service def)
│  ├─ vn/superapp/marketplace/v1/
│  ├─ vn/superapp/delivery/v1/
│  └─ vn/superapp/common/v1/
│     └─ universal_activity.proto
├─ src/main/avro/                            (Avro nếu chọn)
└─ src/main/java/
   ├─ TopicConstants.java                    (tên topic constant)
   ├─ KafkaSerdeConfig.java
   └─ SchemaRegistryConfig.java
```

- **Topic name constant** — KHÔNG hardcode string trong producer/consumer:
  ```
  TopicConstants.FINTECH_WALLET_DEBITED_V1 = "fintech.wallet.debited.v1"
  ```
- **Schema registry** — Confluent / Apicurio; mode `BACKWARD` compat default.
- **Codegen** `.proto` → Java class + TS class qua Gradle plugin.

### 1.3 `web/`

| Component | Trách nhiệm |
|---|---|
| `GlobalExceptionHandler` | `@ControllerAdvice` chuyển exception → response shape chuẩn `{error: {code, message, request_id, details}}` |
| `IdempotencyInterceptor` | Đọc `Idempotency-Key`, dedup qua Redis |
| `RequestLoggingFilter` | Log request/response (sanitized) |
| `TraceIdFilter` | Inject `X-Trace-Id`, propagate |
| `LocaleInterceptor` | Đọc `Accept-Language`, set context |
| `RateLimitFilter` | Bucket4j per user per endpoint |
| `OpenApiCustomizer` | Add security scheme, server URL, error response template |

### 1.4 `security/`

| Component | Trách nhiệm |
|---|---|
| `JwtAuthenticationFilter` | Validate JWT, populate `SecurityContext` |
| `JwtIntrospectClient` | Gọi iam-service introspect, cache 30s |
| `@RequireScope("wallet.write")` | Annotation check scope ở method |
| `@RequireRole("ADMIN")` | Role-based check |
| `MtlsClientConfig` | Mutual TLS cho gRPC service-to-service |
| `PinVerifier` | Verify wallet PIN (Argon2id) — chia sẻ wallet + payment service |

### 1.5 `observability/`

| Component | Trách nhiệm |
|---|---|
| `OpenTelemetryConfig` | Auto-config OTLP exporter, sampling |
| `MetricNamingConvention` | Helper enforce metric name `<service>_<name>_<unit>` |
| `LogSanitizer` | Logback layout strip PII pattern |
| `KafkaTracePropagator` | Inject trace context vào Kafka header |
| `HealthCheckConfig` | Standard `/actuator/health` config |
| `MicrometerCustomizer` | Common tags (service, env, version) cho mọi metric |

### 1.6 `test/`

| Component | Trách nhiệm |
|---|---|
| `PostgresTestContainer` | Reusable Postgres container, init schema |
| `RedisTestContainer` | |
| `KafkaTestContainer` | + Schema Registry |
| `WireMockExtension` | Mock HTTP external (PSP) |
| `JsonAssertions` | Helper assert response shape |
| `Fixtures` | Common test data (user, account, transaction) |

### 1.7 `docs-template/`

```
docs-template/
├─ SERVICE_README_TEMPLATE.md
├─ ADR_TEMPLATE.md
└─ RUNBOOK_TEMPLATE.md
```

Mọi service mới `cp -r docs-template/SERVICE_README_TEMPLATE.md services/<new>/README.md` và fill in.

---

## 2. Frontend shared (`packages/`)

Trùng cấu trúc giữa `superapp-mobile` và `superapp-web` (vì Turborepo workspace).

```
packages/
├─ ui/                       (component lib)
├─ api-client/               (auto-gen từ OpenAPI)
├─ auth/                     (OIDC PKCE flow + token store)
├─ design-tokens/            (color, spacing, typography)
├─ i18n/                     (i18next wrapper)
├─ telemetry/                (Sentry + OTel-web)
└─ utils/                    (date format, currency, validator)
```

### 2.1 `ui/`

- Mobile (RN): `Button`, `Input`, `Card`, `Modal`, `ListItem`, `Avatar`, `Toast`,...
- Web (Next.js): same component nhưng dùng `shadcn/ui` + Tailwind.
- **Design tokens** import từ `design-tokens/` → đồng nhất visual giữa mobile + web.
- Storybook host preview: `storybook.superapp.vn`.
- Test: Jest + RTL + Chromatic visual regression.

### 2.2 `api-client/`

- Generated từ `superapp-backend` OpenAPI bundle (publish npm internal).
- Wrapper TanStack Query hooks:
  ```
  useWalletBalance() → { data, isLoading, error }
  useTransferMoney() → { mutate, isPending }
  ```
- Tự handle:
  - Bearer token (lấy từ `auth/`)
  - Trace ID header inject
  - Idempotency key generator
  - Retry với backoff
  - Error → throw typed error

### 2.3 `auth/`

- OIDC discovery (`/.well-known/openid-configuration`)
- PKCE code challenge generator
- Token store:
  - Mobile: `expo-secure-store` (iOS Keychain / Android Keystore)
  - Web: HttpOnly cookie via Next.js API route (BFF)
- Refresh logic (silent renew khi access < 60s expiry)
- Biometric prompt (mobile) — `expo-local-authentication`

### 2.4 `design-tokens/`

- Color palette (primary, secondary, neutral, semantic)
- Spacing scale (4, 8, 12, 16, 24, 32, 48, 64)
- Typography (font family, size, weight, line-height)
- Radius, shadow, animation curve
- Export:
  - TS object (`tokens.ts`) cho RN
  - CSS variables (`tokens.css`) cho web
  - Figma sync via Tokens Studio plugin

### 2.5 `i18n/`

- i18next wrapper.
- Namespace per feature (`marketplace`, `wallet`,...) — load lazy.
- Format: ICU MessageFormat (số nhiều, ngày).
- Locale: `vi-VN` (mặc định), `en-US`.

### 2.6 `telemetry/`

- Sentry SDK config (DSN từ env).
- OTel-web SDK gửi trace ra backend OTEL Collector.
- Custom event tracking helper.
- PII filter (loại event chứa số thẻ, OTP).

### 2.7 `utils/`

- `formatCurrency(amount, locale="vi-VN")` → "100.000 ₫"
- `formatRelativeTime(date)` → "2 giờ trước"
- `parsePhoneE164(input, country="VN")`
- `validateCccd(value)` → boolean
- `geoDistance(lat1, lng1, lat2, lng2)` → km

---

## 3. Shared schemas (`superapp-backend/shared-libs/events/proto/`)

### 3.1 Proto file structure

```
proto/
├─ vn/superapp/common/v1/
│  ├─ universal_activity.proto      (event chuẩn cross-domain)
│  ├─ money.proto                    (Money type)
│  └─ pagination.proto
├─ vn/superapp/fintech/v1/
│  ├─ wallet_events.proto
│  ├─ payment_events.proto
│  ├─ ledger_service.proto           (gRPC service)
│  └─ wallet_service.proto
├─ vn/superapp/marketplace/v1/
│  ├─ order_events.proto
│  └─ inventory_service.proto
└─ vn/superapp/delivery/v1/
   ├─ trip_events.proto
   ├─ dispatch_service.proto
   └─ geo_service.proto
```

### 3.2 Codegen pipeline

```mermaid
flowchart LR
    PROTO[.proto files] --> GEN1[protoc-java]
    PROTO --> GEN2[protoc-grpc-java]
    PROTO --> GEN3[protoc-ts]
    GEN1 --> JAR1[Maven artifact<br/>events-1.2.3.jar]
    GEN2 --> JAR1
    GEN3 --> NPM1[npm @superapp/events]
    JAR1 --> SVC1[wallet-service]
    JAR1 --> SVC2[order-mp-service]
    NPM1 --> MOB[mobile api-client]
    NPM1 --> WEB[web api-client]
```

### 3.3 Versioning

- Field number: KHÔNG bao giờ tái sử dụng — `reserved <n>` khi xóa.
- Package suffix `v1`, `v2` khi breaking.
- Schema Registry mode `BACKWARD` default.

---

## 4. Matrix Service ↔ Shared Lib

| Service | common | events | web | security | observability | test |
|---|---|---|---|---|---|---|
| iam-service | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| kyc-service | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| wallet-service | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| ledger-service | ✅ | ✅ | — (gRPC only) | ✅ | ✅ | ✅ |
| payment-service | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| catalog-service | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| order-mp-service | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| ... | ... | ... | ... | ... | ... | ... |

Mọi service Java đều phụ thuộc tất cả 6 lib. Trừ ledger-service không expose REST → không cần `web`.

---

## 5. Version Strategy của shared lib

### 5.1 Semver

- `1.0.0` đầu Year 1.
- Minor cho feature mới (thêm event, thêm filter).
- Major cho breaking (đổi method signature, đổi proto field).

### 5.2 Renovate Bot

`.github/renovate.json`:
- Daily scan dep.
- Group internal lib bump thành 1 PR.
- Auto-merge minor + patch nếu test pass.
- Major bump → require manual review.

### 5.3 Compatibility matrix

`docs/skeleton/shared-libs-compat.md` (sẽ tạo trong tương lai):

| Lib version | Spring Boot | Java | Service production |
|---|---|---|---|
| 1.0.x | 3.2.x | 17 | All (Phase 1) |
| 1.1.x | 3.3.x | 17 | All (Phase 2) |
| 2.0.x | 3.4.x | 21 | All (Phase 4) |

Service không được upgrade lệch quá 1 minor so với cluster.

---

## 6. Build & publish

### 6.1 Internal Maven repository

- Nexus / Artifactory cho Java artifacts.
- Gradle settings:
  ```
  repositories {
    maven("https://nexus.superapp.vn/repository/maven-internal/")
    mavenCentral()
  }
  ```

### 6.2 Internal npm registry

- Verdaccio / GitHub Packages.
- `.npmrc`:
  ```
  @superapp:registry=https://npm.superapp.vn/
  ```

### 6.3 Build trigger

- Push tag `events-v1.2.3` trên `superapp-backend` → CI build proto → publish jar + npm.
- Auto bump consumer (Renovate).

---

## 7. Anti-patterns shared lib

- 🚧 **Lib có business logic** → trở thành hidden monolith. Lib chỉ chứa **technical** code (filter, util, schema), KHÔNG business.
- 🚧 **Service nào cũng fork lib** vì "cần modify" → drift. Phải PR upstream rồi rebase.
- 🚧 **Phụ thuộc circular giữa lib** → build hỏng. Vẽ dependency graph rõ ràng.
- 🚧 **Schema event thay đổi mà không bump version** → consumer cũ crash.
- 🚧 **Storybook + design system không sync** với app thực → designer thấy UI khác dev push.
- 🚧 **api-client gen manual** thay vì gen từ OpenAPI → drift backend vs frontend.
- 🚧 **Token store đặt trong `auth` chung cho 3 mobile app** mà không phân biệt scope → Driver app đọc được token Customer.

---

## 8. Checkpoint

1. Thư viện `events/` chứa gì? Khi backend thêm field event, tự động frontend nhận được không?
2. `web/` lib có `IdempotencyInterceptor` — nó hoạt động ra sao?
3. Service nào KHÔNG dùng `web/` lib? Vì sao?
4. Bump major version shared lib khi nào?
5. Renovate Bot làm gì? Auto-merge nào nên cho phép?

---

➡️ **Tiếp theo:** [`08-database-migrations.md`](./08-database-migrations.md) — quản lý schema DB cho 20+ database.
