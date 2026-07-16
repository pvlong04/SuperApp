# 09 — Convention chung toàn dự án

> Quy ước về **naming, branching, commit, code style, error code, logging, metric, test, doc**. Mọi file skeleton khác đều tham chiếu file này.

| Section | Áp dụng |
|---|---|
| 1. Naming | Mọi tài nguyên: service, package, table, topic, REST |
| 2. Branching | Git workflow |
| 3. Commit message | Conventional commits |
| 4. Code style | Java + TypeScript + SQL |
| 5. API versioning | REST + gRPC + Kafka topic |
| 6. Error code | Catalog ↔ `api-catalog.md` §8 |
| 7. Logging | Structured JSON |
| 8. Metric | Prometheus naming |
| 9. Test | Coverage threshold |
| 10. Docs | ADR + README + OpenAPI |

---

## 1. Naming Convention

### 1.1 Tài nguyên

| Loại | Quy ước | Ví dụ |
|---|---|---|
| Repo | `kebab-case` prefix `superapp-` | `superapp-backend`, `superapp-mobile` |
| Service folder | `kebab-case` đuôi `-service` | `wallet-service`, `order-mp-service` |
| Gradle module name | `kebab-case` khớp folder | `wallet-service` |
| Java package base | `vn.superapp.<domain>.<service>` | `vn.superapp.fintech.wallet` |
| Java class | `PascalCase` | `WalletController`, `LedgerService` |
| Java method/var | `camelCase` | `transferMoney`, `userId` |
| Java constant | `UPPER_SNAKE_CASE` | `MAX_PIN_ATTEMPTS` |
| Java enum value | `UPPER_SNAKE_CASE` | `PENDING_CONFIRM` |
| TS file | `kebab-case.ts` hoặc `PascalCase.tsx` (component) | `wallet.service.ts`, `WalletScreen.tsx` |
| TS class/type | `PascalCase` | `WalletTransfer`, `TransferRequest` |
| TS function/var | `camelCase` | `transferMoney`, `userId` |
| DB table | `snake_case` (plural) | `users`, `journal_entries` |
| DB column | `snake_case` | `created_at`, `phone_e164` |
| DB index | `idx_<table>_<col>` | `idx_users_phone_e164` |
| DB FK | `fk_<table>_<ref>` | `fk_orders_user_id` |
| Kafka topic | `<domain>.<aggregate>.<event>.v<n>` | `fintech.wallet.debited.v1` |
| Kafka consumer group | `<service>.<usecase>` | `loyalty-service.earn-points` |
| REST path | `/v<n>/<resource>/<id>/<sub>` (snake_case nếu cần) | `/v1/wallet/transfers/{id}` |
| JSON field | `snake_case` | `recipient_user_id`, `created_at` |
| Header custom | `X-<PascalCase>` | `X-Trace-Id`, `Idempotency-Key` |
| Env variable | `UPPER_SNAKE_CASE` prefix `SA_` | `SA_DB_URL`, `SA_KAFKA_BROKERS` |
| Docker image | `superapp/<service>:<semver>` | `superapp/wallet-service:1.2.3` |
| K8s namespace | `sa-<domain>` | `sa-fintech`, `sa-marketplace` |
| Helm release | `<service>-<env>` | `wallet-service-prod` |
| Secret in Vault | `superapp/<env>/<service>/<key>` | `superapp/prod/wallet-service/db-password` |

### 1.2 Vì sao đồng nhất quan trọng?

Junior thường nhầm: 1 chỗ `user_id`, 1 chỗ `userId`, 1 chỗ `UserID`. Kết quả: serialize/deserialize bug, query SQL fail, code review tốn thời gian.

> **Quy tắc bất di bất dịch:** JSON đi qua API là `snake_case`. DB column là `snake_case`. Java code dùng `camelCase` và mapper (Jackson + JPA `@Column(name=...)`) chuyển đổi.

---

## 2. Branching Strategy

### 2.1 Trunk-based development

- `main` luôn deploy được lên staging.
- Feature branch **short-lived** (≤ 3 ngày), merge nhanh.
- KHÔNG có `develop` branch (nhánh dài hơi gây drift).

### 2.2 Branch naming

```
<type>/<TICKET-ID>-<short-desc-kebab>
```

| Type | Khi nào | Ví dụ |
|---|---|---|
| `feat/` | Feature mới | `feat/JIRA-1234-p2p-transfer` |
| `fix/` | Bug fix | `fix/JIRA-5678-pin-locked-msg` |
| `chore/` | Build, config, deps | `chore/JIRA-9-bump-spring-3.2` |
| `docs/` | Tài liệu | `docs/JIRA-12-update-api-catalog` |
| `refactor/` | Refactor không đổi behavior | `refactor/JIRA-33-extract-saga` |
| `test/` | Thêm test | `test/JIRA-44-wallet-it-suite` |
| `perf/` | Perf tuning | `perf/JIRA-55-cache-balance` |
| `hotfix/` | Khẩn cấp prod | `hotfix/INC-007-stuck-payout` |

### 2.3 Release branch

- KHÔNG dùng release branch thông thường.
- Chỉ tạo `release/x.y` khi cần hotfix một bản cũ đã deploy.

### 2.4 Merge strategy

- **Squash merge** vào main → 1 commit/PR, lịch sử sạch.
- Merge queue (GitHub) ENABLED cho mọi PR vào main:
  - Tránh PR conflict nhau khi parallel merge.
  - Tự rebase trước khi gộp.

---

## 3. Commit Message — Conventional Commits

### 3.1 Format

```
<type>(<scope>): <subject>

<body>

<footer>
```

### 3.2 Type

- `feat`, `fix`, `chore`, `docs`, `refactor`, `test`, `perf`, `build`, `ci`, `revert`

### 3.3 Scope

Tên service hoặc module: `(wallet)`, `(order-mp)`, `(infra)`.

### 3.4 Subject

- Tiếng Anh, lowercase, không dấu chấm cuối.
- < 72 ký tự.
- Imperative mood: "add" không phải "added".

### 3.5 Body

- Giải thích "vì sao", không phải "cái gì" (cái gì xem diff).
- Wrap 80 ký tự.

### 3.6 Footer

- `Refs: JIRA-1234` hoặc `Closes: #42`.
- `BREAKING CHANGE: <description>` nếu có.

### 3.7 Ví dụ

```
feat(wallet): support p2p transfer with step-up auth

Adds /v1/wallet/transfers endpoint with PIN verification and risk
score check. Step-up auth triggered when amount >= 20M VND.

Refs: JIRA-1234
```

---

## 4. Code Style

### 4.1 Java

- Java 17.
- **Spotless** Gradle plugin enforce **Google Java Format** (4 space, max 100 col).
- Import order: java → javax → org → com → vn.superapp (vendor blocks).
- KHÔNG dùng wildcard import.
- Final cho mọi field DTO, value object.
- Records cho DTO immutable: `record TransferRequest(String recipientPhone, BigDecimal amount, String message) {}`.
- Avoid `@Data` Lombok với entity domain (mutable, equality nhầm). Dùng records hoặc explicit getter.

### 4.2 TypeScript

- TS strict mode (`strict: true` trong tsconfig).
- **ESLint** (eslint-config-airbnb-typescript) + **Prettier** (single quote, 2 space, trailing comma).
- Tránh `any` — dùng `unknown` + narrowing.
- Function component cho React; KHÔNG dùng class component.
- Prefer named export.

### 4.3 SQL

- **pgFormatter** (4 space).
- Keywords UPPERCASE: `SELECT`, `FROM`, `WHERE`.
- Identifier `snake_case`.
- 1 statement per line cho DDL.

### 4.4 YAML / TOML

- 2 space indent.
- Quote string khi chứa `:`, `#`, hoặc number-like.

### 4.5 Pre-commit hook

- `.husky/pre-commit` chạy: lint + format check.
- `lint-staged` chỉ chạy trên file changed.

---

## 5. API Versioning

### 5.1 REST

- URL prefix: `/v1/...`
- Breaking change → `/v2/...`, giữ song song `v1` **ít nhất 6 tháng**.
- Non-breaking (thêm field optional) — không bump version.

### 5.2 gRPC / Protobuf

- Package có suffix version: `package vn.superapp.wallet.v1;`
- KHÔNG remove field; chỉ `reserved <number>`.
- Field mới thêm cuối, optional.

### 5.3 Kafka topic

- Suffix `.v1` trong tên topic.
- Schema registry (Avro/Protobuf) — `BACKWARD` compatibility mặc định.

---

## 6. Error Code

### 6.1 Format

```
<DOMAIN>_<REASON>
```

Tất cả UPPER_SNAKE_CASE.

### 6.2 Catalog tập trung

Mọi error code khai báo trong `docs/06-api-design/api-catalog.md` §8. KHÔNG khai báo error mới trong code mà không cập nhật catalog.

### 6.3 Response shape

```json
{
  "error": {
    "code": "WALLET_INSUFFICIENT_BALANCE",
    "message": "Số dư ví không đủ",
    "request_id": "uuid",
    "details": { "current_balance": 50000, "required": 100000 }
  }
}
```

- `message` dịch theo `Accept-Language`.
- KHÔNG bao giờ trả stack trace ra client.

---

## 7. Logging

### 7.1 Structured JSON

Mỗi log dòng = 1 JSON object:

```json
{
  "timestamp": "2026-05-11T10:00:00.123+07:00",
  "level": "INFO",
  "service": "wallet-service",
  "version": "1.2.3",
  "trace_id": "abc123",
  "span_id": "def456",
  "user_id": "uuid",
  "message": "P2P transfer succeeded",
  "context": {
    "transaction_id": "uuid",
    "amount": 100000
  }
}
```

### 7.2 Level

- `ERROR` — bug, exception unhandled. Trigger alert.
- `WARN` — bất thường nhưng tự xử lý được (retry success).
- `INFO` — business event quan trọng (order placed, payment captured).
- `DEBUG` — tắt mặc định prod.

### 7.3 PII Redaction

> **KHÔNG bao giờ log:** CCCD, PAN, CVV, OTP, password, PIN, KYC document URL.

Sanitizer ở `shared-libs/observability`:
- Mask `\d{12,16}` → `****1234` (chỉ giữ 4 số cuối).
- Drop field name match regex `(password|pin|otp|cvv|pan|secret)`.
- Audit access tới log có PII (chỉ DPO + Compliance được xem).

### 7.4 Sampling

- 100% log level INFO+ cho service P0 (wallet, ledger, payment).
- 10% log INFO cho service không critical (notification).
- Trace sampling: 100% lỗi, 5% success (configurable).

---

## 8. Metric Naming (Prometheus)

### 8.1 Format

```
<service>_<metric_name>_<unit>{labels}
```

- snake_case.
- Đơn vị bắt buộc cuối: `_total` (counter), `_seconds` (latency), `_bytes`, `_ratio`.
- Tránh label cardinality cao (đừng put `user_id` làm label).

### 8.2 Chuẩn 4 RED metric cho mọi service

| Metric | Loại | Mô tả |
|---|---|---|
| `<svc>_requests_total` | Counter | `{method, path, status}` |
| `<svc>_request_duration_seconds` | Histogram | `{method, path, status}` |
| `<svc>_errors_total` | Counter | `{error_code}` |
| `<svc>_inflight_requests` | Gauge | đang xử lý |

### 8.3 Business metric

| Service | Metric |
|---|---|
| `wallet-service` | `wallet_transfers_total`, `wallet_pin_failures_total` |
| `ledger-service` | `ledger_post_duration_seconds`, `ledger_balance_drift_total` |
| `payment-service` | `payment_authorize_duration_seconds{provider}`, `payment_capture_total{provider, status}` |
| `dispatch-service` | `dispatch_match_duration_seconds`, `dispatch_no_driver_total{zone}` |
| `order-mp-service` | `mp_orders_placed_total`, `mp_saga_compensation_total{step}` |

### 8.4 Alert example

- `mp_saga_compensation_total` rate > 5/phút → P1.
- `ledger_balance_drift_total` > 0 → P0.
- `wallet_pin_failures_total` rate > 100/phút (toàn hệ) → P1 (suspect brute force).

---

## 9. Test

### 9.1 File suffix

- Unit: `*Test.java` / `*.spec.ts` — chỉ JUnit/Jest, không IO.
- Integration: `*IT.java` / `*.e2e.ts` — có Testcontainers / supertest.
- E2E mobile: Detox `*.e2e.ts`.
- E2E web: Playwright `*.spec.ts`.

### 9.2 Coverage threshold

| Service tier | Threshold |
|---|---|
| Fintech (wallet, ledger, payment) | ≥ 80% |
| Marketplace, Delivery core | ≥ 70% |
| Notification, Search | ≥ 60% |
| Admin internal | ≥ 50% |

Enforced bởi Sonarqube + Jacoco trong CI quality gate.

### 9.3 Test pyramid

- Nhiều unit, vừa integration, ít E2E.
- Mỗi PR fix bug **phải** có unit test reproduce trước khi fix.

### 9.4 Testcontainers

- Mỗi integration test dùng container thật (Postgres, Redis, Kafka).
- KHÔNG mock DB — vì sao: mock pass, prod fail do dialect khác.
- Reuse container giữa test class (Testcontainers reuse mode).

---

## 10. Documentation

### 10.1 README per service

Mọi service có `README.md` ở root, chứa:
- Purpose (1 đoạn)
- Port (HTTP, gRPC, management)
- Dependencies (DB, Kafka topic, downstream service)
- How to run local
- How to test
- Runbook link (Grafana dashboard, alert pages)
- Owner team

Template trong `superapp-backend/shared-libs/docs-template/SERVICE_README_TEMPLATE.md`.

### 10.2 OpenAPI

Mỗi service có `src/main/resources/openapi/spec.yaml`:
- Spec-first hoặc annotation-driven (Springdoc OpenAPI).
- CI check: spec.yaml ↔ code consistent.
- Published to internal Swagger UI hub.

### 10.3 ADR — Architecture Decision Record

Mọi quyết định kiến trúc lớn:
- File `docs/03-architecture/adr/000X-<title-kebab>.md`
- Format Michael Nygard:
  ```
  # ADR-000X: Title
  
  ## Status: Proposed | Accepted | Deprecated | Superseded by ADR-Y
  
  ## Context
  ## Decision
  ## Consequences
  ```
- Mỗi ADR có discussion trên PR.

### 10.4 Runbook

Mỗi alert có runbook tương ứng tại `docs/runbooks/<alert-name>.md`:
- Triệu chứng
- Cách verify
- Mitigation steps
- Escalation path

---

## 11. Anti-patterns

- 🚧 **Đặt `userId` chỗ này, `user_id` chỗ kia** — chọn 1 style và stick. JSON là `snake_case`.
- 🚧 **Tự tạo error code không khai báo trong catalog** → mobile không handle được.
- 🚧 **Log object có PII không qua sanitizer** → vi phạm NĐ 13.
- 🚧 **Commit message "fix bug", "update"** → useless cho git blame 6 tháng sau.
- 🚧 **Long-running feature branch** (> 1 tuần) → merge conflict hell.
- 🚧 **Squash mất lịch sử** trong PR lớn → dùng squash khi merge vào main, nhưng giữ commit chi tiết trong branch.
- 🚧 **Hardcode magic number** (vd `15 * 60`) → dùng constant có tên (`RESERVATION_TTL_SECONDS`).
- 🚧 **Test coverage 100% nhưng toàn test getter/setter** → focus business logic.
- 🚧 **ADR sau khi đã code xong 3 tháng** → ADR phải trước, hoặc tại thời điểm quyết định.
- 🚧 **README chỉ có "TODO"** → blocker khi onboard.

---

## 12. Checkpoint cho onboard

Dev mới đọc file này, trong 30 phút phải trả lời:

1. Tên repo backend là gì? Tên Gradle module cho service wallet là gì?
2. Java package base cho `order-mp-service` là gì?
3. Kafka topic cho event "order đã đặt" tên gì?
4. Branch name khi sửa bug PIN lock?
5. Coverage threshold cho `payment-service` bao nhiêu?

Tự thấy không nhớ → review file lại.

---

➡️ **Tiếp theo:** [`01-repo-strategy.md`](./01-repo-strategy.md) — chốt 4 repo trước khi đi sâu skeleton.
