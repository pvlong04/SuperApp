# Super App — Documentation Hub

> Đây là **nguồn duy nhất của sự thật** cho định hướng sản phẩm, kiến trúc, và roadmap của dự án Super App.
> Kiến trúc: **Modular Monolith** · 20 Bounded Contexts · 106 JPA Entities · Spring Boot (Gradle)

---

## 📋 Tổng Quan & Yêu Cầu

| File | Nội dung |
|---|---|
| [00-overview.md](./00-overview.md) | Vision, mission, value proposition, market positioning |
| [01-business-requirements.md](./01-business-requirements.md) | BRD chi tiết, stakeholder, NFR, KPI |
| [system-analysis.md](./system-analysis.md) | **Phân tích toàn bộ hệ thống** — 5 domain groups, 106 entities, 275 API, flows |
| [git-pre-push-checklist.md](./git-pre-push-checklist.md) | Quy tắc trước khi push code |

## 📐 Use Cases

| File | Nội dung |
|---|---|
| [02-use-cases/marketplace.md](./02-use-cases/marketplace.md) | Browse → Checkout → Return |
| [02-use-cases/delivery.md](./02-use-cases/delivery.md) | Food, Ride, Parcel, Dispatch logic |
| [02-use-cases/fintech.md](./02-use-cases/fintech.md) | Wallet, Ledger, Payment, KYC |
| [02-use-cases/cross-domain.md](./02-use-cases/cross-domain.md) | Loyalty, Voucher, Referral, Tier |

## 📊 Kiến Trúc & ERD (HTML — mở bằng trình duyệt)

| File | Nội dung |
|---|---|
| [erd_module_overview.html](./erd_module_overview.html) | Tổng quan kiến trúc 20 module + cross-module refs |
| [erd_details.html](./erd_details.html) | ERD chi tiết từng module (Mermaid diagrams) |
| [erd_fields_explained.html](./erd_fields_explained.html) | Giải thích từng field trong mọi entity |
| [activity_diagrams.html](./activity_diagrams.html) | Sơ đồ hoạt động các luồng nghiệp vụ |
| [sequence_diagrams.html](./sequence_diagrams.html) | Sơ đồ tuần tự giao tiếp giữa modules |
| [business_overview.html](./business_overview.html) | Tổng quan nghiệp vụ kinh doanh |

## 🗂️ Domain & API Design

| File | Nội dung |
|---|---|
| [04-domain-design/entities.md](./04-domain-design/entities.md) | Entity catalog — schema bảng + ERD Mermaid |
| [06-api-design/api-catalog.md](./06-api-design/api-catalog.md) | API catalog — 275 endpoints (REST/WebSocket) |

## 📚 Learning Track (cho junior)

| File | Nội dung |
|---|---|
| [learning/README.md](./learning/README.md) | Mục lục + glossary 60+ thuật ngữ |
| [learning/01-tong-quan-he-thong.md](./learning/01-tong-quan-he-thong.md) | Bird's eye view hệ thống |
| [learning/02-nghiep-vu-fintech.md](./learning/02-nghiep-vu-fintech.md) | Wallet/Ledger/KYC/PSP |
| [learning/03-nghiep-vu-marketplace.md](./learning/03-nghiep-vu-marketplace.md) | Shopee-like commerce |
| [learning/04-nghiep-vu-delivery.md](./learning/04-nghiep-vu-delivery.md) | Grab-like delivery |
| [learning/05-nghiep-vu-cross-cutting.md](./learning/05-nghiep-vu-cross-cutting.md) | Auth/Loyalty/Voucher |
| [learning/06-cong-nghe-de-xuat.md](./learning/06-cong-nghe-de-xuat.md) | Tech stack đề xuất |

## 🏗️ Skeleton (cấu trúc dự án)

| File | Nội dung |
|---|---|
| [skeleton/README.md](./skeleton/README.md) | Mục lục + cây thư mục tổng |
| [skeleton/01-repo-strategy.md](./skeleton/01-repo-strategy.md) | Repo strategy |
| [skeleton/02-backend-skeleton.md](./skeleton/02-backend-skeleton.md) | Backend Spring Boot modules |
| [skeleton/03-mobile-skeleton.md](./skeleton/03-mobile-skeleton.md) | React Native apps |
| [skeleton/04-web-skeleton.md](./skeleton/04-web-skeleton.md) | Next.js web apps |
| [skeleton/05-infrastructure.md](./skeleton/05-infrastructure.md) | Docker Compose + K8s |
| [skeleton/06-cicd.md](./skeleton/06-cicd.md) | CI/CD pipeline |
| [skeleton/07-shared-libs.md](./skeleton/07-shared-libs.md) | Shared libraries |
| [skeleton/08-database-migrations.md](./skeleton/08-database-migrations.md) | Flyway migrations |
| [skeleton/09-conventions.md](./skeleton/09-conventions.md) | Naming/branching/commit conventions |

---

## Cách dùng tài liệu

- Mọi feature mới phải có **ID trace** về 1 hoặc nhiều mục `BR-*` trong `01-business-requirements.md`.
- Tham khảo `system-analysis.md` để hiểu tổng thể hệ thống trước khi code.
- Mở các file `.html` bằng trình duyệt để xem ERD, flow diagrams.
- Mọi schema event phải tuân schema chuẩn ở `02-use-cases/cross-domain.md` §8.

*Cập nhật: 2026-06-04 · 106 entities · 20 modules*
