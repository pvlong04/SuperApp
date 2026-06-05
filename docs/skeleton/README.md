# Skeleton Track — Bộ khung dự án SuperApp

> Tài liệu chỉ dẫn **bao nhiêu repo, cây thư mục mỗi repo, file gì nằm đâu, build/deploy chạy ra sao**. Đọc xong, dev mới có thể onboard 1 ngày và bắt tay code.
>
> ⚠️ **Lưu ý kiến trúc (2026-06-04):** Skeleton mô tả kiến trúc **microservices lý tưởng** (30 service, 4 repo, Kafka, gRPC, K8s).
> Codebase hiện tại là **Modular Monolith** (1 Spring Boot app, 20 modules, 106 JPA entities, MySQL, Redis, Qdrant, MinIO).
> Khi đọc "30 service" → thực tế là **20 modules** trong cùng 1 project. Khi đọc "Kafka" → **Spring ApplicationEvent**.
> Backend structure thực tế: `src/main/java/org/example/supperapp/module/{identity,session,user,...}/entity/`.

---

## 1. Dành cho ai?

- ✅ Tech Lead / Architect chuẩn bị setup repo
- ✅ DevOps / SRE setup infra + CI/CD
- ✅ Backend / Mobile / Web dev mới onboard
- ✅ PM / Product muốn hiểu tốc độ triển khai

---

## 2. Cây thư mục tổng (high-level)

SuperApp = **4 git repo độc lập**:

```
🌐 Git Org: superapp/

├─ 📦 superapp-backend/           ~30 microservice (Java/Spring + Go)
├─ 📱 superapp-mobile/            3 React Native app
├─ 💻 superapp-web/               3 Next.js app
└─ ⚙️ superapp-infra/             Helm + Terraform + ArgoCD + Docker Compose
```

Xem chi tiết: [`01-repo-strategy.md`](./01-repo-strategy.md).

---

## 3. Cấu trúc track

```mermaid
flowchart TD
    A[09 — Conventions<br/>foundation] --> B[01 — Repo Strategy<br/>4 repo]
    B --> C[02 — Backend Skeleton<br/>~30 service]
    C --> D[07 — Shared Libs]
    D --> E[08 — DB Migrations]
    B --> F[03 — Mobile Skeleton]
    B --> G[04 — Web Skeleton]
    B --> H[05 — Infrastructure]
    H --> I[06 — CI/CD]
```

| # | File | Mục đích |
|---|---|---|
| 9 | [09-conventions.md](./09-conventions.md) | Naming, branching, commit, code style, error code, logging, metric, test, doc |
| 1 | [01-repo-strategy.md](./01-repo-strategy.md) | Monorepo vs Multi-repo; chốt 4 repo hybrid |
| 2 | [02-backend-skeleton.md](./02-backend-skeleton.md) | Cây thư mục backend, layered structure, bảng 30 service |
| 7 | [07-shared-libs.md](./07-shared-libs.md) | Backend lib (common/events/web/...) + Frontend packages |
| 8 | [08-database-migrations.md](./08-database-migrations.md) | Flyway, partition, MongoDB, Cassandra, seed |
| 3 | [03-mobile-skeleton.md](./03-mobile-skeleton.md) | React Native 3 app, navigation, state, auth |
| 4 | [04-web-skeleton.md](./04-web-skeleton.md) | Next.js Admin/Merchant/Landing |
| 5 | [05-infrastructure.md](./05-infrastructure.md) | Docker Compose, K8s/Helm, Terraform, Istio, observability |
| 6 | [06-cicd.md](./06-cicd.md) | GitHub Actions + ArgoCD pipeline |

---

## 4. Thứ tự đọc đề xuất

| Role | Bắt buộc | Tham khảo |
|---|---|---|
| **Tech Lead** | 09 → 01 → 02 → 05 → 06 | 03, 04, 07, 08 |
| **Backend dev** | 09 → 02 → 07 → 08 | 06 |
| **Mobile dev** | 09 → 03 → 07 | 06 |
| **Frontend (Web) dev** | 09 → 04 → 07 | 06 |
| **DevOps / SRE** | 09 → 05 → 06 → 08 | 02 |
| **PM / Product** | 01 (overview) | (không cần đi sâu) |

Thời gian đọc tổng: ~5 giờ cho 1 vai trò, ~10 giờ cho người đọc hết.

---

## 5. Cây thư mục đầy đủ (preview)

### 5.1 `superapp-backend/`

```
superapp-backend/
├─ build.gradle.kts
├─ settings.gradle.kts            (include 30 service module + 6 lib + 4 gateway)
├─ gradle/libs.versions.toml      (single source of truth versions)
├─ services/                      (30 service folder)
├─ shared-libs/                   (common, events, web, security, observability, test)
├─ gateways/                      (4 API gateway tách theo client)
├─ tools/                         (proto-gen, openapi-bundle, migration-runner)
└─ .github/workflows/             (pr, main, release, nightly-integration)
```

### 5.2 `superapp-mobile/`

```
superapp-mobile/
├─ package.json + turbo.json
├─ apps/{customer,driver,merchant}-app/
├─ packages/{ui,api-client,auth,design-tokens,i18n,telemetry,utils}/
└─ scripts/
```

### 5.3 `superapp-web/`

```
superapp-web/
├─ package.json + turbo.json
├─ apps/{admin,merchant-portal,landing}/
├─ packages/{ui,api-client,auth,design-tokens,charts,i18n,telemetry,utils}/
└─ scripts/
```

### 5.4 `superapp-infra/`

```
superapp-infra/
├─ docker-compose/                (dev local stack)
├─ helm-charts/                   (generic chart + values per service per env)
├─ k8s/                           (namespace, network policy, Istio config)
├─ terraform/                     (modules + environments)
├─ argocd/                        (app-of-apps + applications)
└─ scripts/                       (bootstrap, backup, DR)
```

---

## 6. Map skeleton ↔ docs khác

| Tài liệu | Sử dụng để |
|---|---|
| `learning/01-tong-quan-he-thong.md` §4 | Bounded context map — input cho `02-backend-skeleton.md` §4 bảng 30 service |
| `learning/06-cong-nghe-de-xuat.md` §11 | Service × Tech matrix |
| `04-domain-design/entities.md` | Quyết định DB + storage cho mỗi service |
| `06-api-design/api-catalog.md` §8 | Error code catalog dùng trong `09-conventions.md` §6 |
| `01-business-requirements.md` §4 (NFR) | SLO + autoscaling target trong `05-infrastructure.md` §3 |

---

## 7. Sau khi đọc xong skeleton

**Tech Lead làm gì?**
1. Tạo 4 git repo (template repo có pre-config).
2. Setup CI/CD (copy `.github/workflows/` từ skeleton).
3. Bootstrap Terraform staging.
4. Bootstrap K8s cluster + ArgoCD.
5. Setup Vault + first secret.

**Dev backend bắt đầu service mới làm gì?**
1. `cp -r services/wallet-service services/new-service`.
2. Đổi tên package, port, DB name (xem `02-backend-skeleton.md` §4 bảng).
3. Viết Flyway V001.
4. Tạo OpenAPI spec.
5. Tạo Helm values trong `superapp-infra/helm-charts/values/`.
6. Tạo ArgoCD application.
7. PR.

**Dev mobile bắt đầu feature mới?**
1. `cp -r apps/customer-app/src/features/wallet apps/customer-app/src/features/new`.
2. Đổi tên, viết screen + hook + api.
3. Đăng ký route trong `RootNavigator.tsx`.
4. PR.

---

## 8. Roadmap skeleton

| Phase | Mốc | Skeleton item cần |
|---|---|---|
| Phase 1 (T1–T4) | Wallet kernel | 6 service: iam, kyc, wallet, ledger, payment, notification + 1 gateway. EKS staging. Mobile placeholder. |
| Phase 2 (T5–T6) | Marketplace pilot | + 9 service MP. Merchant Portal web. Customer app marketplace feature. |
| Phase 3 (T7–T9) | Delivery pilot 1 quận | + 8 service DL (Go cho real-time). Driver app. Restaurant app. |
| Phase 4 (T10–T11) | Scale + BNPL | Multi-region. ML risk service. Recommendation. |
| Year-End | Hardening | Full 30 service. License NHNN. |

---

## 9. Bảng 30 service rút gọn (xem chi tiết `02-backend-skeleton.md` §4)

| Domain | Service |
|---|---|
| Cross / IAM | iam-service, kyc-service |
| FinTech | wallet, ledger, payment, card, bank-link, settlement, reconciliation, risk |
| Marketplace | catalog, inventory, cart, order-mp, pricing-mp, search, review, promotion, seller |
| Delivery | driver, restaurant, trip, dispatch (Go), pricing-fare, geo, location-stream (Go), tracking (Go) |
| Cross | loyalty, notification, referral, support, cdp, recommendation |
| Gateway | api-gateway-{customer, driver, merchant, admin} |

---

## 10. Anti-patterns chung (tóm tắt)

- 🚧 Bắt đầu với 30 repo riêng → ops overhead lớn. Mono backend ngay.
- 🚧 Helm chart riêng mỗi service → 30 chart. Dùng generic + values per service.
- 🚧 DB chia chung → coupling. Mỗi service 1 user DB riêng.
- 🚧 Secret commit git → leak. Vault + ExternalSecrets.
- 🚧 Click console AWS thay vì Terraform → drift.
- 🚧 `kubectl apply` prod manual → state ngoài git. GitOps qua ArgoCD.
- 🚧 Bỏ qua canary cho P0 service → bug lan toàn user.

---

## 11. Liên kết quay lại tài liệu khác

| Đọc tiếp | Khi nào |
|---|---|
| [`../learning/`](../learning/) | Junior chưa hiểu nghiệp vụ |
| [`../04-domain-design/entities.md`](../04-domain-design/entities.md) | Cần schema DB cho service mới |
| [`../06-api-design/api-catalog.md`](../06-api-design/api-catalog.md) | Cần endpoint contract |
| [`../00-overview.md`](../00-overview.md) | Vision tổng |
| [`../01-business-requirements.md`](../01-business-requirements.md) | BR-IDs + NFR |

---

**🚀 Bắt đầu:** [`09-conventions.md`](./09-conventions.md) — đọc đầu tiên, mọi file khác tham chiếu.
