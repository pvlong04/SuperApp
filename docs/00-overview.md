# Super App — Tổng quan sản phẩm

> Tài liệu định vị (Product Vision) — nguồn duy nhất của sự thật về **chúng ta đang xây gì và cho ai**. Mọi quyết định kiến trúc, ưu tiên feature, allocation phải tham chiếu về đây.

---

## 1. Tuyên bố sứ mệnh (Mission)

> Mang đến **một tài khoản số duy nhất** giúp người dùng Việt Nam **mua sắm, di chuyển, thanh toán và quản lý tài chính** trong cùng một ứng dụng — nhanh, an toàn, có thưởng.

## 2. Tầm nhìn (Vision)

Trong 3 năm: trở thành Top 3 Super App tại Việt Nam đo bằng **MAU + GMV + Wallet TPV**, có lãi gộp dương từ phí thanh toán + commission marketplace + commission delivery, đặt nền tảng mở rộng FinTech (BNPL, savings, micro-loan, insurance).

## 3. Vấn đề người dùng đang gặp

| Persona | Pain hiện tại |
|---|---|
| **Người tiêu dùng đô thị 22–40 tuổi** | Phải mở 4–5 app (Shopee + Grab/Be + MoMo + Banking + Zalo OA) cho cùng một chuỗi nhu cầu hằng ngày. KM rời rạc, point/voucher không dùng chéo. |
| **Người bán nhỏ (SMEs)** | Phí thanh toán cao, không có vốn lưu động, công cụ marketing hạn chế, dữ liệu khách hàng nằm ở nền tảng lớn. |
| **Tài xế / shipper** | Thu nhập phân mảnh, không có sản phẩm tài chính phù hợp, không có loyalty với hệ sinh thái. |
| **Nhà hàng / cửa hàng địa phương** | Phụ thuộc 1–2 nền tảng, chiết khấu cao 25–30%, chậm thanh toán T+7. |

## 4. Đề xuất giá trị (Value Proposition)

### Cho End-User
- **1 KYC – mọi dịch vụ:** đăng ký 1 lần, dùng được Marketplace + Delivery + Wallet.
- **Ví là trái tim:** số dư dùng để mua, đi xe, ăn uống, chuyển khoản, đầu tư ngắn hạn.
- **Loyalty thống nhất:** điểm tích chung, cashback chung, tier chung.
- **Một lịch sử giao dịch duy nhất:** thuế, hóa đơn, công nợ minh bạch.

### Cho Merchant / Seller
- Phí thanh toán **rẻ hơn 30–40%** so với cổng truyền thống (do dùng wallet nội bộ).
- **Settlement T+1** thay vì T+7.
- Công cụ marketing built-in: push, voucher, livestream, cross-sell sang Delivery.
- **Vốn lưu động** (BNPL/ứng vốn) dựa trên dòng tiền thực trong hệ thống.

### Cho Driver
- Nhận tip / lương qua Wallet, không phí rút.
- Sản phẩm tài chính phù hợp: bảo hiểm, ứng lương theo giờ.
- Membership: nhận đơn ưu tiên khi đạt tier.

## 5. Định vị thị trường

```
                    │  Vertical app   │   Super App
────────────────────┼─────────────────┼───────────────────────
  E-commerce        │ Shopee, Lazada  │ ── chúng ta ──→
  Ride/Delivery     │ Grab, Be, Gojek │ ── chúng ta ──→
  Wallet/Payment    │ MoMo, ZaloPay   │ ── chúng ta ──→
  Banking digital   │ Cake, Timo, MB  │
```

**Đối thủ trực tiếp:** Grab (đã super), ShopeePay, MoMo (đang super hóa), ZaloPay.
**Khác biệt:** xây native 3-trụ ngay từ đầu — không phải bolt-on. Wallet không phải feature, **Wallet là kernel**.

## 6. Mục tiêu kinh doanh (Business Objectives)

| Mốc | KPI mục tiêu |
|---|---|
| End Phase 1 (T4) | 1.000 internal user; Wallet hoạt động ổn định |
| End Phase 2 (T6) | 10 merchant pilot, 5.000 MAU, GMV 500 triệu/tháng |
| End Phase 3 (T9) | 50 driver, 30 restaurant pilot tại 1 quận; 20.000 MAU |
| End Phase 4 (T11) | 100.000 MAU; Wallet TPV 50 tỷ/tháng |
| End Year 1 (T12) | 200.000 MAU; có doanh thu phí thanh toán thật từ merchant |
| Year 2 | 1M MAU; break-even gross margin |
| Year 3 | 5M MAU; Top 3 super app theo Wallet TPV |

## 7. Nguyên tắc thiết kế sản phẩm

1. **Wallet-first.** Mọi flow thanh toán default về Wallet, fallback mới qua bank/card.
2. **One identity.** Một user — một KYC — một loyalty.
3. **API-first.** Mọi service expose API trước, UI sau.
4. **Mobile-first.** 90% MAU sẽ đến từ mobile, web là phụ trợ.
5. **Compliance by design.** Mọi feature FinTech phải pass legal review trước khi code.
6. **Observability is non-negotiable.** Không có log/metric/trace — không deploy.
7. **Data flywheel.** Mọi event đều log vào data lake để phục vụ ML personalization & fraud.
8. **Idempotent everywhere.** Mọi API có side-effect phải idempotency key.

## 8. Out-of-Scope (giai đoạn 1 năm đầu)

- Mở rộng quốc tế.
- Bảo hiểm, insurance broker.
- Securities / chứng khoán.
- Cho vay tiêu dùng quy mô lớn (chỉ BNPL nhỏ).
- B2B marketplace (chỉ B2C, C2C).
- Live commerce / livestream production studio.

## 9. Giả định & rủi ro lớn nhất

| Rủi ro | Mitigation |
|---|---|
| Không xin được giấy phép trung gian thanh toán | Hợp tác white-label với ví đã có license trong T1–T18, song song xin license riêng |
| Burn rate vượt ngân sách | Mỗi phase có "go/no-go gate" đo bằng KPI cứng |
| Không đạt được supply (driver/merchant) | Phase 3 chỉ pilot 1 quận, geofence chặt |
| NĐ 13/2023 (data protection) phạt nặng | DPO từ T1, audit nội bộ mỗi quý |
| Cạnh tranh nhân sự fintech VN | Cap 1–2 senior, còn lại growth từ junior + tools (AI assistant, codegen) |

## 10. Cấu trúc tài liệu hệ thống

- `00-overview.md` — *(this file)*
- `01-business-requirements.md` — BRD chi tiết, NFR, KPI.
- `02-use-cases/` — chi tiết theo từng domain (marketplace, delivery, fintech, cross-domain).
- `04-domain-design/entities.md` — entity catalog, ERD Mermaid.
- `06-api-design/api-catalog.md` — API catalog 275 endpoints.
- `system-analysis.md` — phân tích toàn bộ hệ thống (106 entities, 20 modules, flows).
- `erd_module_overview.html` — kiến trúc module (mở bằng trình duyệt).
- `erd_details.html` — ERD chi tiết từng module.
- `erd_fields_explained.html` — giải thích từng field.
- `activity_diagrams.html` — sơ đồ hoạt động.
- `sequence_diagrams.html` — sơ đồ tuần tự.
- `business_overview.html` — tổng quan nghiệp vụ.
- `learning/` — track tự học cho junior.
- `skeleton/` — bộ khung dự án.
- `git-pre-push-checklist.md` — quy tắc pre-push.
