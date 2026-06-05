# Learning Track — Hướng dẫn nghiệp vụ + công nghệ SuperApp

> Track tự học dành cho **junior (<2 năm kinh nghiệm)** muốn hiểu nghiệp vụ và công nghệ của một Super App (Shopee + Grab + Ví) trước khi viết dòng code đầu tiên.
>
> ⚠️ **Lưu ý kiến trúc (2026-06-04):** Nội dung learning mô tả kiến trúc **microservices lý tưởng** (30 service, Kafka, gRPC).
> Codebase hiện tại implement **Modular Monolith** (1 Spring Boot app, 20 modules, 106 JPA entities, Spring ApplicationEvent).
> Khi đọc "Kafka" → hiểu là **Spring Event**. Khi đọc "service X" → hiểu là **module X** trong cùng JVM.
> Xem schema thực tế tại: `erd_details.html`, `erd_fields_explained.html`, source code `module/*/entity/`.

---

## 1. Dành cho ai?

- ✅ Bạn mới tốt nghiệp / 1–2 năm kinh nghiệm backend / full-stack
- ✅ Bạn chưa hiểu nghiệp vụ FinTech / E-commerce / Delivery
- ✅ Bạn cần biết "vẽ" hệ thống Super App trước khi code
- ❌ Bạn đã làm fintech 5 năm — file này quá cơ bản với bạn

---

## 2. Bạn sẽ nhận được gì?

Đọc xong 7 file dưới đây, bạn sẽ có khả năng:

1. **Giải thích bằng lời** cho người khác Super App gồm gì, vận hành ra sao.
2. **Đọc tài liệu BRD / Use Case** (`01-business-requirements.md`, `02-use-cases/*`) và hiểu mọi thuật ngữ.
3. **Trace** một feature mới từ `BR-*` ID → entity → API → tech stack.
4. **Tham gia thiết kế** kiến trúc service mới mà không bị "đứng hình" vì lạ thuật ngữ.
5. **Tránh** ~50 anti-patterns thường gặp khi xây Super App lần đầu.

---

## 3. Cấu trúc track + thứ tự đọc

```mermaid
flowchart TD
    A[01 — Tổng quan hệ thống] --> B[06 — Công nghệ đề xuất]
    B --> C[02 — Nghiệp vụ FinTech<br/>kernel]
    C --> D[03 — Marketplace]
    C --> E[04 — Delivery]
    D --> F[05 — Cross-cutting]
    E --> F
```

| # | File | Mục đích | Thời gian đọc kỹ |
|---|---|---|---|
| 1 | [01-tong-quan-he-thong.md](./01-tong-quan-he-thong.md) | Bird's eye view — 3 trụ + shared kernel + roadmap | ~45 phút |
| 2 | [06-cong-nghe-de-xuat.md](./06-cong-nghe-de-xuat.md) | Tech stack mô tả — biết "cần gì" | ~60 phút |
| 3 | [02-nghiep-vu-fintech.md](./02-nghiep-vu-fintech.md) | Wallet/Ledger/KYC/PSP — **kernel** | ~90 phút |
| 4 | [03-nghiep-vu-marketplace.md](./03-nghiep-vu-marketplace.md) | Shopee-like — catalog/cart/order | ~60 phút |
| 5 | [04-nghiep-vu-delivery.md](./04-nghiep-vu-delivery.md) | Grab-like — dispatch/surge/tracking | ~60 phút |
| 6 | [05-nghiep-vu-cross-cutting.md](./05-nghiep-vu-cross-cutting.md) | Auth/Loyalty/Voucher/Notification | ~75 phút |

**Tổng:** ~6.5 giờ đọc kỹ. Cộng làm bài tập checkpoint cuối mỗi file → ~3 tuần học part-time.

---

## 4. Tài liệu tham chiếu (sau khi xong learning track)

| File | Mục đích |
|---|---|
| [`../00-overview.md`](../00-overview.md) | Vision, mission, KPI 3 năm |
| [`../01-business-requirements.md`](../01-business-requirements.md) | BRD đầy đủ, BR-IDs |
| [`../02-use-cases/`](../02-use-cases/) | Use case chi tiết 4 domain |
| [`../04-domain-design/entities.md`](../04-domain-design/entities.md) | **Entity catalog** — schema bảng + ERD |
| [`../06-api-design/api-catalog.md`](../06-api-design/api-catalog.md) | **API catalog** — list endpoint REST/gRPC/Kafka |

---

## 5. Cách kiểm tra mình đã học được

Trả lời được **5 câu** sau là bạn đã master track:

1. SuperApp khác "3 app cài chung 1 máy" ở điểm cốt lõi nào?
2. Vì sao ví user là **Liability** trong sổ kế toán của ta?
3. Place Order saga có 5 bước — kể tên + nêu compensation cho 1 bước fail.
4. Dispatch engine chọn driver dựa trên những factor gì? Vì sao H3 tốt hơn Geohash?
5. Voucher funding source có 3 loại — vì sao việc phân biệt là quan trọng cho ledger?

Sau đó: làm hết **5 mini-exercise** cuối mỗi file (file 01, 02, 03, 04, 05). Mỗi cái mất 30 phút trở lên.

---

## 6. Convention & ký hiệu

Trong toàn bộ track, bạn sẽ thấy:

| Ký hiệu | Nghĩa |
|---|---|
| ⭐ | Use case / topic quan trọng nhất |
| 🚧 | Anti-pattern — **không làm thế này** |
| 💡 | Tip |
| 🔗 | Cross-reference đến doc khác |
| 🔒 | Field PII / nhạy cảm |
| ✶ | Index bắt buộc |
| ⚠️ | Cảnh báo nghiêm trọng |

Mỗi file có:
- **Bảng map đầu file** — chỉ ra section nào trỏ về `BR-*` / `UC-*` IDs.
- **Anti-patterns** ở cuối — sai lầm thường gặp.
- **Checkpoint** — 5 câu hỏi + 1 mini-exercise.
- **Glossary** — từ điển thuật ngữ.

---

## 7. Glossary tổng hợp (60+ thuật ngữ)

### A. Sản phẩm & kinh doanh

| Thuật ngữ | Nghĩa |
|---|---|
| Super App | App tích hợp nhiều dịch vụ chia chung kernel |
| Shared Kernel | Service dùng chung cho mọi domain |
| Kernel | Hạt nhân (= FinTech/Wallet trong dự án này) |
| MAU / DAU | Monthly / Daily Active User |
| GMV | Gross Merchandise Value — tổng GTGD |
| AOV | Average Order Value |
| TPV | Total Payment Volume |
| KPI cứng | Chỉ số phải đạt mới qua phase mới |
| North Star Metric | KPI duy nhất đo sức khỏe sản phẩm |
| Cross-sell | Bán chéo giữa các trụ |
| Retention D30 | Tỉ lệ user còn dùng app sau 30 ngày |
| Cohort | Nhóm user cùng kỳ |

### B. FinTech

| Thuật ngữ | Nghĩa |
|---|---|
| Ledger | Sổ cái kế toán |
| Journal Entry | Bút toán |
| DR / CR | Debit / Credit |
| Asset / Liability / Equity / Revenue / Expense | 5 loại tài khoản kế toán |
| Double-entry | Kế toán đôi |
| Append-only | Chỉ thêm |
| Reversing entry | Bút toán đảo chiều để sửa |
| Idempotency | Gọi nhiều lần cho cùng kết quả |
| KYC / KYB | Know Your Customer / Business |
| AML | Anti-Money Laundering |
| eKYC | Electronic KYC qua AI |
| Liveness | Kiểm tra người thật |
| 3DS | 3D Secure (OTP thẻ) |
| PCI DSS | Tiêu chuẩn bảo mật thẻ |
| PAN | Primary Account Number (số thẻ) |
| Tokenization | Thay PAN bằng token |
| PSP | Payment Service Provider |
| Acquirer / Issuer | NH nhận / phát hành thẻ |
| Settlement | Quy trình chuyển tiền cho merchant |
| Reconciliation | Đối khớp số liệu |
| Chargeback | Khiếu nại đòi hoàn từ bank |
| Float | Tiền tạm trong ví |
| TGTT | Trung gian thanh toán (giấy phép NHNN) |
| DPO | Data Protection Officer (NĐ 13) |
| NaPas | Operator card scheme nội địa VN |
| VietQR | Chuẩn QR liên ngân hàng |
| BNPL | Buy Now Pay Later |

### C. Marketplace

| Thuật ngữ | Nghĩa |
|---|---|
| SKU | Stock Keeping Unit |
| Variant | Biến thể (màu/size) |
| EAV | Entity-Attribute-Value (schema linh hoạt) |
| Cart | Giỏ hàng |
| Place Order | Hành động tạo đơn |
| Saga | Chuỗi local TX + compensation |
| Orchestration | Có service điều phối |
| Choreography | Mỗi service tự phản ứng |
| Compensation | Bước hoàn tác |
| Outbox pattern | Bảng đệm event chờ publish |
| Reserve inventory | Giữ chỗ tồn kho tạm |
| Oversell | Bán quá số tồn |
| TTL | Time To Live |
| Snapshot price | Khóa giá lúc đặt |
| Fulfillment | Quá trình hoàn tất đơn |
| Dispute | Khiếu nại escalate |
| Pessimistic lock | `SELECT FOR UPDATE` |
| Optimistic lock | Dùng version column |

### D. Delivery

| Thuật ngữ | Nghĩa |
|---|---|
| Dispatch | Ghép đơn ↔ driver |
| Offer | Lời mời gửi driver |
| Acceptance rate | Tỉ lệ accept |
| Surge | Hệ số nhân giá theo cung-cầu |
| ETA | Estimated Time of Arrival |
| Geo-index | Cấu trúc tìm kiếm không gian |
| Geohash | Mã hóa lat/lng → chuỗi |
| H3 | Lưới hexagon (Uber) |
| PostGIS | Extension Postgres không gian |
| Pickup window | Thời gian chờ khách |
| No-show | Khách không xuất hiện |
| Sticky session | LB cố định 1 instance |
| Pub/Sub | Publisher/Subscriber bus |
| Zone | Khu vực địa lý |
| Partition (Kafka) | Phân mảnh để parallel |
| WebSocket | Kết nối 2 chiều realtime |
| SSE | Server-Sent Events (1 chiều) |

### E. Cross-cutting & Hạ tầng

| Thuật ngữ | Nghĩa |
|---|---|
| IDP | Identity Provider |
| OAuth2 | Protocol authorization |
| OIDC | OpenID Connect |
| JWT | JSON Web Token |
| PKCE | Proof Key for Code Exchange (mobile) |
| Refresh Token Rotation | Cấp lại refresh mỗi lần dùng |
| MFA | Multi-Factor Authentication |
| TOTP | Time-based OTP (Google Authenticator) |
| SSO | Single Sign-On |
| Scope | Phạm vi quyền |
| RBAC | Role-Based Access Control |
| Voucher DSL | JSON định nghĩa điều kiện voucher |
| Funding source | Bên trả tiền giảm giá |
| Atomic INCR | Tăng atomic Redis |
| Adapter pattern | Wrapper bên thứ 3 |
| Throttle | Hạn tần suất |
| Universal Activity Event | Event schema chuẩn cross-domain |
| CDP | Customer Data Platform |
| Bounded Context | Ranh giới ngữ nghĩa (DDD) |
| Microservice | Service nhỏ, độc lập deploy |
| BFF | Backend-For-Frontend |
| API Gateway | Cửa ngõ duy nhất từ ngoài |
| Service Mesh | Lớp networking giữa service (Istio) |
| mTLS | Mutual TLS 2 chiều |
| Observability | Logs + Metrics + Traces |
| OpenTelemetry | Chuẩn observability |
| SLA / SLO / SLI | Service Level Agreement / Objective / Indicator |
| p99 / p95 | Phần trăm phân vị latency |
| RPO / RTO | Recovery Point / Time Objective |
| ACID | Atomicity, Consistency, Isolation, Durability |
| CAP | Consistency, Availability, Partition tolerance |
| Eventual Consistency | Đồng nhất sau cùng |
| Canary | Rollout % nhỏ trước |
| GitOps | Quản lý infra qua git |
| 12-Factor App | Best practice cloud-native |

---

## 8. Liên kết tới BR-IDs (matrix)

| Section trong learning | BR-IDs liên quan |
|---|---|
| §02 — Wallet + Ledger | BR-FT-01..15 |
| §02 — KYC | BR-COR-05, BR-FT-15 |
| §02 — Settlement | BR-FT-12, 13 |
| §02 — Reconciliation | BR-FT-12 |
| §02 — Fraud | BR-FT-14 |
| §03 — Catalog + Cart | BR-MP-01..04 |
| §03 — Order saga | BR-MP-05, 06 |
| §03 — Return | BR-MP-07 |
| §03 — Seller KYB | BR-MP-09 |
| §04 — Food/Ride/Parcel | BR-DL-01, 02, 03 |
| §04 — Dispatch | BR-DL-05 |
| §04 — Tracking | BR-DL-06 |
| §04 — Surge | BR-DL-11 |
| §05 — Auth + MFA | BR-COR-01, 02 |
| §05 — Loyalty | BR-COR-07 |
| §05 — Voucher | BR-COR-08 |
| §05 — Referral | BR-COR-09 |
| §05 — Notification | BR-COR-06 |
| §05 — Support | BR-COR-10 |

---

## 9. Sau khi xong learning track

1. Đọc lại `01-business-requirements.md` — bạn sẽ nhận ra mọi yêu cầu trong đó.
2. Đọc lại `02-use-cases/*` — hiểu flow chi tiết, mọi state, mọi event.
3. Đọc `04-domain-design/entities.md` — biết schema bảng.
4. Đọc `06-api-design/api-catalog.md` — biết endpoint nào cho việc gì.
5. Bắt đầu code Phase 1: Wallet kernel (theo `00-overview.md` §6).

---

## 10. Phản hồi & nâng cấp

Nếu bạn (hoặc người mới khác) thấy:
- 1 khái niệm khó hiểu → ghi vào issue (cải thiện file)
- 1 anti-pattern thiếu → bổ sung
- 1 bài tập không làm được → review file đó

**Mục tiêu:** sau 6 tháng, không ai cần học theo lối truyền miệng nữa.

---

**Chúc bạn học vui & tránh được các bẫy thường gặp! 🚀**
