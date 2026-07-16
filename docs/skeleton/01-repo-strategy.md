# 01 — Chiến lược Repository

> Quyết định **bao nhiêu git repo**, **chia theo gì**, **đồng bộ ra sao** — là quyết định kiến trúc lớn ảnh hưởng tốc độ team trong 3 năm tới.

---

## 1. Monorepo vs Multi-repo

### 1.1 Định nghĩa

| Mô hình | Mô tả |
|---|---|
| **Monorepo** | 1 git repo chứa tất cả service + frontend + infra |
| **Multi-repo** | Mỗi service / app 1 repo riêng |
| **Hybrid** (recommend) | Vài repo lớn, chia theo stack/quyền |

### 1.2 Tradeoff

| Khía cạnh | Monorepo (1 repo) | Multi-repo (30+ repo) | Hybrid (4 repo) |
|---|---|---|---|
| Refactor cross-service | ✅ Dễ (1 PR) | ❌ Khó (N PR đồng bộ) | ⚠️ Tùy |
| Build time | ❌ Lâu nếu không có incremental | ✅ Nhanh per repo | ⚠️ Tùy |
| Onboarding | ⚠️ Clone nặng | ✅ Clone repo cần | ✅ Vừa |
| Permission | ❌ Khó RBAC fine-grained | ✅ Per repo | ✅ Phân theo nhóm |
| PCI scope | ❌ Audit toàn repo | ✅ Cách ly | ✅ Cách ly khi cần |
| Tool yêu cầu | Bazel/Nx/Turborepo (CI biết changed) | Nothing đặc biệt | Per-repo tool |
| Atomic deploy | ✅ 1 commit = nhiều service | ⚠️ Phải orchestrate | ⚠️ Tùy |
| Shared library version | ✅ 1 phiên bản | ❌ Drift dễ | ⚠️ Cần Renovate |

### 1.3 Khi monorepo phù hợp?

- Team < 50 dev cùng stack.
- Refactor cross-service thường xuyên.
- Có tool incremental build (Bazel/Nx/Gradle composite).

### 1.4 Khi multi-repo phù hợp?

- Team > 100 dev, nhiều stack khác nhau.
- Service có yêu cầu compliance riêng (PCI scope).
- Vendor / partner code chia sẻ.

---

## 2. Đề xuất cho SuperApp: **Hybrid 4 repo**

```mermaid
flowchart LR
    BE[superapp-backend<br/>~30 service Java/Spring<br/>+ Go service<br/>Gradle multi-module]
    MOB[superapp-mobile<br/>3 RN app + shared<br/>Turborepo]
    WEB[superapp-web<br/>3 Next.js app + shared<br/>Turborepo]
    INFRA[superapp-infra<br/>Helm + Terraform + K8s<br/>+ ArgoCD config]
    
    BE -. proto/openapi .-> MOB
    BE -. proto/openapi .-> WEB
    INFRA -. deploy .-> BE
    INFRA -. deploy .-> WEB
```

### 2.1 4 repo

| Repo | Nội dung | Tool quản lý | Team owner |
|---|---|---|---|
| `superapp-backend` | 30 service (Java + Go) + shared-libs + 4 gateway | Gradle 8 multi-module + composite build | Backend team |
| `superapp-mobile` | 3 React Native app + packages chung (ui, auth, api-client) | Turborepo + pnpm workspaces | Mobile team |
| `superapp-web` | 3 Next.js app (admin/merchant/landing) + packages chung | Turborepo + pnpm workspaces | Frontend team |
| `superapp-infra` | Docker Compose / Helm / K8s manifest / Terraform / ArgoCD | Terragrunt + Helmfile | DevOps / SRE |

### 2.2 Lý do hybrid

- **Backend monorepo (1 repo, 30 module)**: Refactor cross-service rất hay xảy ra Phase 1–2 (vd thêm field event mới — phải đụng 3 service). Gradle composite build + change detection giúp CI chỉ build module đổi.
- **Mobile/Web riêng**: Stack khác (TypeScript vs Java), team khác. Turborepo lo incremental cho mobile + web.
- **Infra riêng**: SRE cần RBAC chặt; mọi PR phải qua review SRE; tách ra để không lẫn với code.

### 2.3 Repo tách thêm khi nào?

| Repo có thể tách thêm sau | Lý do |
|---|---|
| `superapp-pci` (wallet + ledger + card + payment) | Khi xin **PCI DSS Level 1** audit — cần isolation tuyệt đối |
| `superapp-data` (Spark, dbt, ML model) | Khi Data team ≥ 10 người, stack hoàn toàn khác |
| `superapp-design-system` | Khi design system ra v2 và publish npm public |

> **Quy tắc:** đợi đến khi có **lý do rõ ràng** (compliance / quy mô / vendor) mới tách. Tách sớm = ops overhead.

---

## 3. Layout 4 repo

### 3.1 `superapp-backend/`

```
superapp-backend/
├─ README.md
├─ build.gradle.kts             (root config: Spotless, SonarQube, Spring BOM)
├─ settings.gradle.kts          (include 30 module)
├─ gradle/
│  ├─ libs.versions.toml        (version catalog)
│  └─ wrapper/
├─ services/                    (30 service)
├─ shared-libs/                 (common, events, web, security, observability, test)
├─ gateways/                    (4 API gateway)
├─ tools/                       (codegen, proto-gen, migration runner)
├─ docker/                      (base image Dockerfile)
├─ .github/workflows/           (CI: pr.yml, main.yml, release.yml)
├─ .editorconfig
├─ .gitignore
└─ docs/                        (link tới docs chính qua submodule hoặc trỏ)
```

Chi tiết: [`02-backend-skeleton.md`](./02-backend-skeleton.md).

### 3.2 `superapp-mobile/`

```
superapp-mobile/
├─ README.md
├─ package.json                 (workspaces)
├─ turbo.json
├─ pnpm-workspace.yaml
├─ apps/
│  ├─ customer-app/
│  ├─ driver-app/
│  └─ merchant-app/
├─ packages/                    (ui, auth, api-client, design-tokens, i18n, telemetry)
├─ tools/                       (scripts: gen-api, gen-icons)
├─ .github/workflows/           (CI mobile)
└─ docs/
```

Chi tiết: [`03-mobile-skeleton.md`](./03-mobile-skeleton.md).

### 3.3 `superapp-web/`

```
superapp-web/
├─ README.md
├─ package.json
├─ turbo.json
├─ pnpm-workspace.yaml
├─ apps/
│  ├─ admin/                    (Next.js — admin console)
│  ├─ merchant-portal/          (Next.js — seller + restaurant)
│  └─ landing/                  (Next.js — marketing)
├─ packages/                    (ui, auth, api-client, charts, i18n, design-tokens)
├─ .github/workflows/
└─ docs/
```

Chi tiết: [`04-web-skeleton.md`](./04-web-skeleton.md).

### 3.4 `superapp-infra/`

```
superapp-infra/
├─ README.md
├─ docker-compose/              (dev local stack)
├─ helm-charts/                 (generic chart + values per service)
├─ k8s/                         (raw manifest — namespace, network policy, Istio)
├─ terraform/                   (modules + environments)
├─ argocd/                      (app definitions, app-of-apps pattern)
├─ scripts/                     (bootstrap, backup, restore)
└─ .github/workflows/           (Terraform plan/apply, Helm lint)
```

Chi tiết: [`05-infrastructure.md`](./05-infrastructure.md).

---

## 4. Đồng bộ giữa các repo

### 4.1 Vấn đề

Khi `superapp-backend` đổi field trong API `POST /v1/wallet/transfers`:
- `superapp-mobile` cần biết để cập nhật DTO TypeScript.
- `superapp-web` cũng vậy.
- Nếu deploy không đồng bộ → mobile cũ gọi backend mới, lỗi field.

### 4.2 Cơ chế đồng bộ

```mermaid
flowchart LR
    BE[superapp-backend<br/>OpenAPI spec.yaml<br/>.proto files] -->|publish artifact| REG[Internal Registry<br/>npm + maven]
    REG --> MOB[superapp-mobile<br/>@superapp/api-client]
    REG --> WEB[superapp-web<br/>@superapp/api-client]
    BE -->|Renovate Bot PR| MOB
    BE -->|Renovate Bot PR| WEB
```

#### A. OpenAPI publish

- Mỗi service backend có `src/main/resources/openapi/spec.yaml`.
- CI tổng hợp 30 spec thành 1 bundle, publish lên npm internal registry: `@superapp/api-client@1.2.3`.
- `superapp-mobile/packages/api-client` và `superapp-web/packages/api-client` install bằng `pnpm add`.

#### B. Proto publish (gRPC)

- File `.proto` trong `superapp-backend/shared-libs/events/proto/`.
- CI build `.proto` → Java stubs (artifact Maven) + TS stubs (npm).
- Service Java consume Maven dependency; TS app consume npm.

#### C. Renovate Bot

- Daily scan các repo.
- Khi `@superapp/api-client` có version mới → tự PR vào `superapp-mobile` + `superapp-web`.
- CI mobile/web chạy test → tự merge nếu pass (cho minor version).

### 4.3 Version semver convention

| Thay đổi | Bump |
|---|---|
| Thêm field optional, thêm endpoint | minor |
| Đổi field name, đổi type, bỏ field | major |
| Sửa bug doc, mô tả | patch |

Mobile/Web tuân thủ `^1.x` (caret) → auto nhận minor + patch, không nhận major.

---

## 5. Branching giữa các repo

Khi feature đụng nhiều repo (vd "P2P transfer" cần BE + Mobile + Web):

1. Mở 3 PR cùng tên branch (`feat/JIRA-1234-p2p-transfer`) trên 3 repo.
2. PR backend merge **trước** vào staging.
3. CI mobile/web pull latest `@superapp/api-client` → test.
4. Sau khi mobile/web pass → merge các PR còn lại.
5. Deploy mobile/web qua app store + CDN.
6. Deploy backend prod sau (đảm bảo backward compat trong 1 sprint).

> **Quy tắc:** backend luôn deploy **trước**, app sau. Backend phải **backward compat** trong 1 sprint để app cũ vẫn chạy.

---

## 6. Migration path nếu muốn đổi repo strategy

### 6.1 Tách 1 service ra repo riêng (vd `wallet-service` cho PCI)

Dùng `git subtree split`:
```
git subtree split -P services/wallet-service -b wallet-only
# Push branch ra repo mới
```

Lưu ý:
- Phải refactor shared-libs dependency thành Maven artifact trước.
- Update CI/CD pipeline 2 repo.
- ADR ghi lại quyết định (xem `09-conventions.md` §10.3).

### 6.2 Ngược lại — gom multi-repo → mono

Hiếm khi xảy ra. Dùng `git subtree add` hoặc `git filter-repo`.

### 6.3 Đổi tool quản lý

| Từ → Đến | Khi nào | Effort |
|---|---|---|
| Gradle multi-module → Bazel | Khi build time > 30 phút, > 100 module | 1–2 quý |
| Turborepo → Nx | Khi cần generator, plugin nâng cao | 1 tuần |
| Yarn → pnpm | Tốc độ + disk space | 1 ngày |

---

## 7. Anti-patterns chiến lược repo

- 🚧 **Bắt đầu với 30 repo riêng** → mỗi service config CI riêng = 30 lần đau khổ. Bắt đầu monorepo, tách khi cần.
- 🚧 **Mono mà không có incremental build** → CI chạy 1h cho 1 PR sửa 1 dòng. Bắt buộc Gradle composite + Turborepo cache.
- 🚧 **Submodule git nested** (repo trong repo) → 99% lần dev quên `git submodule update`. Tránh.
- 🚧 **Copy-paste code giữa repo** → drift logic. Phải dùng shared lib.
- 🚧 **Renovate disabled** → deps cũ, vuln tích lũy → 1 ngày phải refactor hết.
- 🚧 **Mobile/Web đoán field API** thay vì gen từ OpenAPI → run-time bug serialize.
- 🚧 **Backend release chung lúc với mobile** → mobile cũ chết → user nâng cấp app bắt buộc → trải nghiệm tệ.

---

## 8. Checkpoint

1. SuperApp dùng bao nhiêu repo? Tên + nội dung mỗi cái?
2. Khi nào nên tách `wallet-service` ra repo riêng?
3. OpenAPI spec đồng bộ giữa BE → Mobile/Web bằng cách nào?
4. Feature "P2P transfer" cần PR ở những repo nào? Deploy thứ tự ra sao?
5. Semver: thêm field optional bump version gì?

---

➡️ **Tiếp theo:** [`02-backend-skeleton.md`](./02-backend-skeleton.md) — cây thư mục backend chi tiết.
