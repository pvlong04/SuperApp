# Super App — Documentation Hub

> Đây là **nguồn duy nhất của sự thật** cho định hướng sản phẩm, kiến trúc, và roadmap của dự án Super App.

## Cấu trúc

| File | Nội dung |
|---|---|
| [00-overview.md](./00-overview.md) | Vision, mission, value proposition, market positioning |
| [01-business-requirements.md](./01-business-requirements.md) | BRD chi tiết, stakeholder, NFR, KPI |
| [02-use-cases/](./02-use-cases/) | Use case theo từng domain |
| ├─ [marketplace.md](./02-use-cases/marketplace.md) | Browse → Checkout → Return |
| ├─ [delivery.md](./02-use-cases/delivery.md) | Food, Ride, Parcel, Dispatch logic |
| ├─ [fintech.md](./02-use-cases/fintech.md) | Wallet, Ledger, Payment, KYC |
| └─ [cross-domain.md](./02-use-cases/cross-domain.md) | Loyalty, Voucher, Referral, Tier — **chất keo** của super app |

## Đã có (bổ sung mới)

| File | Mục đích |
|---|---|
| [learning/](./learning/) | **Track tự học cho junior** — nghiệp vụ + công nghệ |
| ├─ [README.md](./learning/README.md) | Mục lục + glossary 60+ thuật ngữ |
| ├─ [01-tong-quan-he-thong.md](./learning/01-tong-quan-he-thong.md) | Bird's eye view |
| ├─ [02-nghiep-vu-fintech.md](./learning/02-nghiep-vu-fintech.md) | Wallet/Ledger/KYC/PSP |
| ├─ [03-nghiep-vu-marketplace.md](./learning/03-nghiep-vu-marketplace.md) | Shopee-like |
| ├─ [04-nghiep-vu-delivery.md](./learning/04-nghiep-vu-delivery.md) | Grab-like |
| ├─ [05-nghiep-vu-cross-cutting.md](./learning/05-nghiep-vu-cross-cutting.md) | Auth/Loyalty/Voucher |
| └─ [06-cong-nghe-de-xuat.md](./learning/06-cong-nghe-de-xuat.md) | Tech stack (no code) |
| [04-domain-design/entities.md](./04-domain-design/entities.md) | **Entity catalog** — schema bảng + ERD Mermaid (4 domain) |
| [06-api-design/api-catalog.md](./06-api-design/api-catalog.md) | **API catalog** — REST/gRPC/WebSocket/Kafka topics |
| [skeleton/](./skeleton/) | **Bộ khung dự án** — cấu trúc repo + folder + build + deploy (no code) |
| ├─ [README.md](./skeleton/README.md) | Mục lục skeleton + cây thư mục tổng |
| ├─ [01-repo-strategy.md](./skeleton/01-repo-strategy.md) | 4 repo hybrid (backend/mobile/web/infra) |
| ├─ [02-backend-skeleton.md](./skeleton/02-backend-skeleton.md) | ~30 service Java/Spring + bảng chi tiết |
| ├─ [03-mobile-skeleton.md](./skeleton/03-mobile-skeleton.md) | React Native 3 app (Customer/Driver/Merchant) |
| ├─ [04-web-skeleton.md](./skeleton/04-web-skeleton.md) | Next.js 3 app (Admin/Merchant/Landing) |
| ├─ [05-infrastructure.md](./skeleton/05-infrastructure.md) | Docker Compose + K8s/Helm + Terraform + Istio |
| ├─ [06-cicd.md](./skeleton/06-cicd.md) | GitHub Actions + ArgoCD pipeline |
| ├─ [07-shared-libs.md](./skeleton/07-shared-libs.md) | Backend lib + Frontend packages + proto |
| ├─ [08-database-migrations.md](./skeleton/08-database-migrations.md) | Flyway + partition + Mongo/Cassandra |
| └─ [09-conventions.md](./skeleton/09-conventions.md) | Naming, branching, commit, code style |

## Sắp tới (TODO)

| File | Mục đích |
|---|---|
| `03-architecture/c4-context.md` | C4 Level 1 — system context |
| `03-architecture/c4-container.md` | C4 Level 2 — container view |
| `03-architecture/service-map.md` | Danh sách microservice + dependency |
| `03-architecture/adr/0001-microservices.md` | ADR đầu tiên |
| `04-domain-design/{marketplace,delivery,fintech}.md` | DDD bounded context chi tiết (deep dive) |
| `05-data-design/*.md` | ERD + event schema chi tiết |
| `06-api-design/*.yaml` | OpenAPI spec đầy đủ + gRPC proto |
| `07-non-functional.md` | SLA, capacity model, security baseline |
| `08-roadmap.md` | Sprint breakdown 12 tháng |
| `09-compliance.md` | Pháp lý VN chi tiết |
| `10-tech-stack.md` | Final tech choices + ADR |

## Cách dùng tài liệu

- Mọi feature mới phải có **ID trace** về 1 hoặc nhiều mục `BR-*` trong `01-business-requirements.md`.
- Mọi quyết định kiến trúc lớn phải có 1 ADR trong `03-architecture/adr/`.
- Mọi schema event phải tuân schema chuẩn ở `02-use-cases/cross-domain.md` §8.
