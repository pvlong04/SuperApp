# Business Requirements Document (BRD)

> Tài liệu mô tả **yêu cầu nghiệp vụ tổng hợp** của Super App. Là cầu nối giữa Product Vision (`00-overview.md`) và các tài liệu Use Case chi tiết (`02-use-cases/*`). Mọi yêu cầu chức năng được **trace ID** dạng `BR-<domain>-<num>`.

---

## 1. Các bên liên quan (Stakeholders)

| Vai trò | Quan tâm chính | Quyền quyết định |
|---|---|---|
| Founder / CEO | Vision, gọi vốn, license | Final call mọi quyết định lớn |
| CTO | Kiến trúc, scalability, security | Tech stack, architecture |
| Head of Product | Roadmap, UX, KPI | Feature priority |
| Head of Compliance | Pháp lý, KYC/AML, NĐ13 | Veto power với feature FinTech |
| Engineering Manager | Delivery, team capacity | Sprint planning |
| Head of Operations | Vận hành driver / merchant | SLA vận hành |
| Head of Risk | Fraud, credit risk | Risk threshold |
| Marketing | Acquisition, retention | Voucher budget |
| End User | Sự tiện lợi, an toàn tiền | — (đại diện qua research) |
| Merchant / Driver | Doanh thu, công cụ | — (đại diện qua Ops) |

---

## 2. Phạm vi (Scope)

### 2.1 In-scope (Year 1)
- 3 domain chính: **Marketplace, Delivery, FinTech**.
- 4 ứng dụng: **Customer Mobile, Driver Mobile, Merchant Web/Mobile, Admin Web**.
- Thị trường Việt Nam, ngôn ngữ Việt + Anh.
- Tích hợp PSP: VNPay, Napas (VietQR), 1 ngân hàng đối tác cho topup/withdraw.
- Tích hợp giao vận: nội bộ (driver app riêng), không tích hợp 3rd-party giao vận giai đoạn đầu.

### 2.2 Out-of-scope (Year 1)
- Mở rộng quốc tế.
- Live commerce.
- Cho vay tiêu dùng > 30 ngày.
- Chứng khoán, crypto.
- B2B (bán sỉ).

---

## 3. Yêu cầu chức năng cấp cao (Functional Requirements)

> Chi tiết flow nằm trong `02-use-cases/`. Bảng này là chỉ mục.

### 3.1 Shared / Cross-Domain
| ID | Yêu cầu | Ưu tiên |
|---|---|---|
| BR-COR-01 | Đăng ký tài khoản bằng SĐT + OTP, email tùy chọn | P0 |
| BR-COR-02 | Đăng nhập bằng SĐT/Email + password + MFA (TOTP/biometric) | P0 |
| BR-COR-03 | Đăng nhập với Google/Apple/Facebook | P1 |
| BR-COR-04 | Quản lý profile, address book, payment method | P0 |
| BR-COR-05 | eKYC theo 3 cấp độ (tiered KYC) | P0 |
| BR-COR-06 | Thông báo qua Push, SMS, Email, In-app, Zalo OA | P0 |
| BR-COR-07 | Loyalty point + tier dùng chung 3 domain | P1 |
| BR-COR-08 | Voucher engine dùng chung 3 domain | P1 |
| BR-COR-09 | Referral program | P2 |
| BR-COR-10 | Customer support: chat, ticket, FAQ | P1 |

### 3.2 Marketplace
| ID | Yêu cầu | Ưu tiên |
|---|---|---|
| BR-MP-01 | Browse sản phẩm theo danh mục, filter, sort | P0 |
| BR-MP-02 | Search full-text + gợi ý + filter động | P0 |
| BR-MP-03 | Chi tiết sản phẩm: hình, variant, review, Q&A, seller info | P0 |
| BR-MP-04 | Giỏ hàng (cart) multi-seller | P0 |
| BR-MP-05 | Checkout: chọn địa chỉ, voucher, phương thức thanh toán | P0 |
| BR-MP-06 | Pay-with-Wallet ưu tiên, fallback bank/card | P0 |
| BR-MP-07 | Quản lý đơn: tracking trạng thái, hủy, đổi/trả, refund | P0 |
| BR-MP-08 | Review & rating sau khi nhận hàng | P1 |
| BR-MP-09 | Seller portal: quản lý sản phẩm, đơn, marketing, payout | P0 |
| BR-MP-10 | Inventory: SKU, variant, kho nhiều địa điểm | P1 |
| BR-MP-11 | Promotion: voucher, flash sale, bundle | P1 |
| BR-MP-12 | Recommendation: "for you", "trending", "bought together" | P2 |

### 3.3 Delivery
| ID | Yêu cầu | Ưu tiên |
|---|---|---|
| BR-DL-01 | Đặt giao đồ ăn từ nhà hàng gần | P0 |
| BR-DL-02 | Đặt xe (ride-hailing) — bike, car | P0 |
| BR-DL-03 | Gửi đồ (parcel delivery) | P1 |
| BR-DL-04 | Quote giá tự động dựa trên distance + surge | P0 |
| BR-DL-05 | Driver matching tự động (theo distance + rating + load) | P0 |
| BR-DL-06 | Real-time tracking trên map | P0 |
| BR-DL-07 | Pay-with-Wallet, COD optional cho food/parcel | P0 |
| BR-DL-08 | Rating driver + restaurant sau chuyến/đơn | P1 |
| BR-DL-09 | Driver app: nhận đơn, navigate, in-app chat | P0 |
| BR-DL-10 | Restaurant portal: menu, hours, accept/reject order | P0 |
| BR-DL-11 | Surge pricing theo demand/supply | P1 |
| BR-DL-12 | Schedule order (đặt trước) | P2 |

### 3.4 FinTech / Wallet
| ID | Yêu cầu | Ưu tiên |
|---|---|---|
| BR-FT-01 | Tạo Wallet tự động khi đăng ký | P0 |
| BR-FT-02 | Topup từ thẻ ATM nội địa + Visa/Master | P0 |
| BR-FT-03 | Topup từ bank transfer (NaPas Bank Connect / VietQR) | P0 |
| BR-FT-04 | P2P transfer giữa user trong hệ thống | P0 |
| BR-FT-05 | Pay merchant qua QR (VietQR + dynamic QR nội bộ) | P0 |
| BR-FT-06 | Withdraw về ngân hàng đã liên kết | P0 |
| BR-FT-07 | Bill payment (điện, nước, internet, học phí) | P1 |
| BR-FT-08 | Phone topup | P1 |
| BR-FT-09 | BNPL ("Pay later") cho đơn marketplace | P2 |
| BR-FT-10 | Savings / Earn (gửi tiền vào ví có lãi) | P2 |
| BR-FT-11 | Card tokenization (lưu thẻ an toàn) | P1 |
| BR-FT-12 | Reconciliation tự động T+1 với PSP | P0 |
| BR-FT-13 | Merchant settlement T+1 | P0 |
| BR-FT-14 | Fraud detection engine (rule + ML) | P1 |
| BR-FT-15 | Limit theo cấp KYC | P0 |

---

## 4. Yêu cầu phi chức năng (NFR)

### 4.1 Performance
| Metric | Target |
|---|---|
| API p99 latency (sync) | < 300 ms |
| Search p95 | < 150 ms |
| Map / location update | < 1s end-to-end |
| Payment authorization | < 2s p95 |
| Mobile app cold start | < 2s trên thiết bị mid-range |

### 4.2 Availability
| Hệ thống | SLO |
|---|---|
| Wallet / Ledger / Payment | 99.95% |
| Marketplace Order | 99.9% |
| Delivery dispatch | 99.9% |
| Search, Browse | 99.5% |
| Admin internal | 99.0% |

### 4.3 Scalability
- Mục tiêu Year 2: chịu **5M MAU**, peak 50K RPS, 10K concurrent rides.
- Horizontal scale khi chuyển sang microservices; hiện tại là Modular Monolith.
- Database sharded khi cần (Order, Ledger, Tracking).

### 4.4 Security
- Cross-module communication qua Spring ApplicationEvent + method call (Modular Monolith).
- Tất cả PII mã hóa at-rest (AES-256) + in-transit (TLS 1.3).
- Số thẻ KHÔNG lưu raw — chỉ token (PCI DSS scope).
- Secret quản lý qua Vault, không hardcode.
- Mọi admin action có audit log immutable.
- WAF + DDoS protection cấp edge.

### 4.5 Compliance
- KYC/AML theo Luật PCRT 2022.
- Lưu dữ liệu cá nhân tại Việt Nam (NĐ 53/2022 + NĐ 13/2023).
- Giấy phép trung gian thanh toán NHNN.
- Đăng ký sàn TMĐT với Bộ Công Thương.
- Hóa đơn điện tử TT 78/2021.
- An toàn thông tin cấp độ 3 (NĐ 85/2016) cho hệ thống tài chính.

### 4.6 Usability / Accessibility
- Hỗ trợ tiếng Việt + tiếng Anh.
- WCAG 2.1 level AA cho web.
- Hỗ trợ thiết bị low-end (Android 8+, RAM 2GB).
- Offline-tolerant cho Driver app (đệm trip nếu mất mạng).

### 4.7 Observability
- Metric: Prometheus + Grafana.
- Log: structured JSON → Loki/ELK.
- Trace: OpenTelemetry → Jaeger/Tempo.
- Mỗi module phải có: dashboard, alert, runbook, SLO.

### 4.8 DR / BCP
- RPO ≤ 5 phút cho Wallet/Ledger; ≤ 1h cho khác.
- RTO ≤ 1h cho critical service.
- Multi-AZ ngay từ đầu; multi-region từ Year 2.
- Backup hằng ngày, retention 90 ngày; ledger immutable archive 10 năm.

---

## 5. KPIs cấp tổ chức

### 5.1 Bắc đẩu (North Star)
- **Active Wallet Users / tháng** — đo sự gắn kết của 3 trụ.

### 5.2 KPI từng domain
| Domain | KPI chính |
|---|---|
| User | MAU, DAU, Retention D30 |
| Marketplace | GMV, AOV, Conversion rate, Take rate |
| Delivery | Orders/day, Driver utilization, Avg ETA accuracy |
| FinTech | Wallet TPV, Avg balance, Topup conversion |
| Risk | Fraud loss rate, Chargeback rate |
| Ops | Support ticket / 1000 orders, NPS |

### 5.3 Engineering KPI
- Lead time deploy < 1 ngày.
- Change failure rate < 15%.
- MTTR < 30 phút cho P0.
- Test coverage > 70% cho service tài chính.

---

## 6. Giả định & Ràng buộc

### 6.1 Giả định
- Vốn pháp định 50 tỷ cho license trung gian thanh toán có thể huy động được trong T6.
- Có thể tuyển 2 senior compliance / risk trong T1–T2.
- Đối tác PSP/bank đồng ý hợp tác white-label trong T1–T6 trước khi có license riêng.
- User VN đã quen QR / ví điện tử (penetration > 50%).

### 6.2 Ràng buộc
- Pháp lý NHNN: không được lưu tiền user > 1.000 tỷ trước khi có license riêng → cần giới hạn balance trong giai đoạn pilot.
- Số thẻ ngân hàng phải tokenize qua đối tác có chứng chỉ PCI DSS Level 1.
- Dữ liệu cá nhân không được lưu ngoài Việt Nam.
- Build trên cloud được phép tại VN (AWS/GCP có DC VN hoặc partner local DC).

---

## 7. Tiêu chí chấp nhận (Acceptance) cho từng Phase

| Phase | Acceptance gate |
|---|---|
| Phase 1 | Wallet pass test load 1K RPS; ledger reconcile zero diff trong 7 ngày liên tiếp; pass internal security pentest L1 |
| Phase 2 | 10 merchant ký hợp đồng; 100 đơn thực/ngày; pass compliance review sàn TMĐT |
| Phase 3 | 30 restaurant + 50 driver onboard; trip success rate > 95%; ETA accuracy ±3 phút |
| Phase 4 | Wallet TPV 50 tỷ/tháng; chargeback rate < 0.1%; pass NHNN inspection trial |
| Year 1 | 200K MAU; doanh thu phí thanh toán > 0; có license trung gian thanh toán hoặc cam kết được ký |

---

## 8. Phụ lục: Trace Matrix (sample)

| Business Req | Use Case | Module liên quan | API |
|---|---|---|---|
| BR-MP-06 | UC-MP-Checkout | order, wallet, payment | POST /orders, walletService.debit() |
| BR-FT-04 | UC-FT-P2P-Transfer | wallet, notification | POST /wallet/transfers |
| BR-DL-05 | UC-DL-Matching | driver, ride, food | driverService.findCandidates() |
| ... | ... | ... | ... |

> Trace matrix đầy đủ sẽ generate tự động từ OpenAPI + use case khi vào phase implementation.
