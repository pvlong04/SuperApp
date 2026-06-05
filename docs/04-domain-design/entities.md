# Entity Catalog — SuperApp

> ⚠️ **DISCLAIMER (2026-06-04):** File này mô tả **schema thiết kế lý tưởng** (PostgreSQL, UUID, double-entry ledger, multi-warehouse).
> Codebase thực tế đã implement **106 JPA entities** khác biệt đáng kể:
>
> | Trong file này | Codebase thực tế |
> |---|---|
> | PostgreSQL (UUID, TIMESTAMPTZ, JSONB) | **MySQL** (Long auto-increment, LocalDateTime, JSON) |
> | `journal_entries` + `accounts` (double-entry) | **wallet_transactions** (append-only, balance_after) |
> | `payment_intents`, `card_tokens` | **payments** + **payment_methods** + **transactions** |
> | `sellers` + `seller_kyb` | **merchants** (module.merchant) + **shops** (module.catalog) |
> | `product_variants` | **skus** (module.catalog) |
> | `inventories` + `warehouses` (multi-warehouse) | **skus.stock** + **skus.version** (@Version) |
> | Owner: `iam-service`, `ledger-service` | Owner: **module.identity**, **module.wallet** (Modular Monolith) |
>
> **Để xem schema THỰC TẾ theo code, tham khảo:**
> - `erd_details.html` — ERD Mermaid diagram cho 106 entities
> - `erd_fields_explained.html` — Giải thích từng field
> - Source code: `src/main/java/org/example/supperapp/module/*/entity/`
>
> **BaseEntity (hầu hết entities extend):**
> ```java
> @MappedSuperclass
> public abstract class BaseEntity {
>     @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
>     @CreatedDate LocalDateTime createdAt;
>     @LastModifiedDate LocalDateTime updatedAt;
>     @CreatedBy String createdBy;
>     @LastModifiedBy String updatedBy;
> }
> ```
> **Ngoại lệ:** `User` dùng `UUID id` (GenerationType.UUID). Một số entity (Restaurant, Driver) tự quản lý `Long id` + `createdAt`.

---

**Nội dung bên dưới là schema THIẾT KẾ ban đầu — dùng làm tham khảo, KHÔNG phải source of truth.**

---

## A. Cross-cutting / IAM

### A.1 `users` — Tài khoản gốc

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | Khóa chính |
| phone_e164 | VARCHAR(20) | UNIQUE NOT NULL ✶ 🔒 | SĐT chuẩn E.164 (vd +84901234567) |
| email | VARCHAR(255) | UNIQUE NULL ✶ 🔒 | Tùy chọn |
| password_hash | VARCHAR(255) | NULL | Argon2id; null nếu chỉ OAuth |
| wallet_pin_hash | VARCHAR(255) | NULL | PIN ví riêng biệt password |
| status | ENUM | NOT NULL DEFAULT 'ACTIVE' | ACTIVE / SUSPENDED / DELETED |
| locale | VARCHAR(10) | DEFAULT 'vi-VN' | Ngôn ngữ |
| referrer_user_id | UUID | FK users(id) NULL | Người giới thiệu |
| created_at | TIMESTAMPTZ | NOT NULL | |

**Owner:** `iam-service` · **Storage:** Postgres · **Cardinality (Y2):** 5M · **PII:** Yes

### A.2 `user_profiles`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| user_id | UUID | PK, FK users(id) | |
| display_name | VARCHAR(100) | | |
| avatar_url | TEXT | | |
| date_of_birth | DATE | 🔒 | |
| gender | ENUM | | M / F / OTHER |
| bio | TEXT | | |

**Owner:** `iam-service` · **Storage:** Postgres · **Cardinality (Y2):** 5M

### A.3 `addresses`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| label | VARCHAR(50) | | "Nhà", "Công ty" |
| recipient_name | VARCHAR(100) | NOT NULL 🔒 | |
| recipient_phone | VARCHAR(20) | NOT NULL 🔒 | |
| line1 | TEXT | NOT NULL | Số nhà, đường |
| ward | VARCHAR(100) | | |
| district | VARCHAR(100) | NOT NULL | |
| province | VARCHAR(100) | NOT NULL | |
| postal_code | VARCHAR(10) | | |
| lat | DECIMAL(9,6) | | |
| lng | DECIMAL(9,6) | | |
| is_default | BOOLEAN | DEFAULT false | |

**Owner:** `iam-service` · **Storage:** Postgres · **Cardinality (Y2):** ~10M (avg 2/user)

### A.4 `devices`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| platform | ENUM | | IOS / ANDROID / WEB |
| device_id | VARCHAR(255) | UNIQUE | Fingerprint |
| push_token | TEXT | NULL 🔒 | FCM / APNs token |
| last_seen_at | TIMESTAMPTZ | | |
| trusted | BOOLEAN | DEFAULT false | Sau MFA confirm |

**Owner:** `iam-service` · **Storage:** Postgres · **Cardinality (Y2):** ~15M

### A.5 `sessions`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| device_id | UUID | FK devices(id) | |
| refresh_token_hash | VARCHAR(255) | UNIQUE 🔒 | SHA-256 của refresh token |
| issued_at | TIMESTAMPTZ | NOT NULL | |
| expires_at | TIMESTAMPTZ | NOT NULL ✶ | |
| revoked_at | TIMESTAMPTZ | NULL | |
| ip | INET | | |
| user_agent | TEXT | | |

**Owner:** `iam-service` · **Storage:** Postgres + Redis (active session) · **Cardinality (Y2):** ~100M (rolling 90 ngày)

### A.6 `kyc_records`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| level | ENUM | NOT NULL | L0 / L1 / L2 / L3 |
| status | ENUM | NOT NULL | PENDING / APPROVED / REJECTED / EXPIRED |
| full_name | VARCHAR(255) | 🔒 | Trùng CCCD |
| id_number | VARCHAR(50) | UNIQUE NULL ✶ 🔒 | Số CCCD |
| id_type | ENUM | | CCCD / CMND / PASSPORT / DRIVING_LICENSE |
| dob | DATE | 🔒 | |
| address | TEXT | 🔒 | |
| provider | VARCHAR(50) | | VNPT_EKYC / FPT_AI / MANUAL |
| provider_ref | VARCHAR(255) | | Mã tham chiếu nhà cung cấp |
| selfie_url | TEXT | 🔒 | S3 key |
| document_urls | JSONB | 🔒 | List S3 keys của giấy tờ |
| approved_at | TIMESTAMPTZ | NULL | |
| reviewer_id | UUID | NULL | Admin nếu manual review |

**Owner:** `kyc-service` · **Storage:** Postgres + S3 (document) · **Cardinality (Y2):** ~6M · **PII:** Critical

### A.7 `roles`, `permissions`, `user_roles` (RBAC nội bộ)

```
roles(id PK, name UNIQUE, description)
permissions(id PK, code UNIQUE, description) -- vd "wallet.freeze"
role_permissions(role_id FK, permission_id FK, PK composite)
user_roles(user_id FK, role_id FK, PK composite)
```

Áp dụng cho Admin/CS/Compliance/Risk — không phải end-user.

### A.8 `notification_preferences`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| user_id | UUID | PK FK users(id) | |
| push_enabled | BOOLEAN | DEFAULT true | |
| sms_enabled | BOOLEAN | DEFAULT true | |
| email_enabled | BOOLEAN | DEFAULT true | |
| zalo_enabled | BOOLEAN | DEFAULT false | |
| marketing_optin | BOOLEAN | DEFAULT false | NĐ 13 |
| quiet_hours_start | TIME | | |
| quiet_hours_end | TIME | | |

**Owner:** `notification-service`

### A.9 ERD — IAM

```mermaid
erDiagram
    users ||--|| user_profiles : has
    users ||--o{ addresses : owns
    users ||--o{ devices : owns
    users ||--o{ sessions : has
    devices ||--o{ sessions : authenticates
    users ||--o{ kyc_records : submits
    users ||--o{ user_roles : assigned
    user_roles }o--|| roles : refs
    roles ||--o{ role_permissions : has
    role_permissions }o--|| permissions : refs
    users ||--|| notification_preferences : has
```

---

## B. FinTech / Wallet

### B.1 `accounts` — Tài khoản kế toán (logical)

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| owner_type | ENUM | NOT NULL | USER / MERCHANT / PLATFORM / PARTNER |
| owner_id | UUID | NULL | NULL với hệ thống |
| type | ENUM | NOT NULL ✶ | CUSTOMER_WALLET / MERCHANT_COLLECTION / PSP_CLEARING / PLATFORM_REVENUE / BANK_CLEARING / SUSPENSE / LIABILITY / REVENUE / FEE |
| currency | CHAR(3) | NOT NULL DEFAULT 'VND' | ISO 4217 |
| status | ENUM | NOT NULL DEFAULT 'ACTIVE' | ACTIVE / FROZEN / CLOSED |

**Owner:** `ledger-service` · **Storage:** Postgres · **Cardinality (Y2):** ~10M (1–2 account/user + system accounts)

### B.2 `transactions` — Nhóm logic của journal entries

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | tx_id |
| type | ENUM | NOT NULL ✶ | TOPUP / WITHDRAW / P2P / QR_PAY / ORDER_PAY / REFUND / SETTLEMENT / FEE / ADJUSTMENT / REVERSAL |
| status | ENUM | NOT NULL ✶ | PENDING / POSTED / FAILED / REVERSED |
| amount | DECIMAL(20,4) | NOT NULL | Số tiền gross |
| currency | CHAR(3) | NOT NULL | |
| initiator_user_id | UUID | NULL ✶ | |
| ref_type | VARCHAR(50) | | ORDER / TRIP / P2P / PSP |
| ref_id | VARCHAR(100) | ✶ | ID bên ngoài |
| external_ref_id | VARCHAR(255) | NULL ✶ | PSP transaction id |
| idempotency_key | VARCHAR(255) | UNIQUE NULL ✶ | Header `Idempotency-Key` |
| posted_at | TIMESTAMPTZ | | |
| meta | JSONB | | |

**Owner:** `ledger-service` · **Storage:** Postgres partition theo tháng · **Cardinality (Y2):** ~1B (1B+ giao dịch nhỏ) — phải partition + archive

### B.3 `journal_entries` — APPEND-ONLY ⚠️

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | BIGSERIAL | PK | |
| tx_id | UUID | FK transactions(id) NOT NULL ✶ | |
| account_id | UUID | FK accounts(id) NOT NULL ✶ | |
| direction | ENUM | NOT NULL | DR / CR |
| amount | DECIMAL(20,4) | NOT NULL CHECK > 0 | |
| currency | CHAR(3) | NOT NULL | Phải = transactions.currency |
| posted_at | TIMESTAMPTZ | NOT NULL ✶ | |
| meta | JSONB | | |

**Constraint cấp nghiệp vụ:** với mỗi `tx_id`, tổng amount DR = tổng amount CR (invariant double-entry).

**Owner:** `ledger-service` · **Storage:** Postgres partition theo tháng · **Cardinality (Y2):** ~2B+ · **Append-only — KHÔNG UPDATE, KHÔNG DELETE**

### B.4 `balance_snapshots` — Derived view

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| account_id | UUID | PK FK accounts(id) | |
| balance | DECIMAL(20,4) | NOT NULL | |
| currency | CHAR(3) | NOT NULL | |
| last_journal_id | BIGINT | NOT NULL | Cursor |
| computed_at | TIMESTAMPTZ | NOT NULL | |

**Owner:** `wallet-service` · **Storage:** Postgres + Redis cache · Có thể rebuild từ `journal_entries` bất cứ lúc nào.

### B.5 `wallet_pins`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| user_id | UUID | PK FK users(id) | |
| pin_hash | VARCHAR(255) | NOT NULL 🔒 | Argon2id, salt random |
| fail_count | SMALLINT | DEFAULT 0 | Reset khi success |
| locked_until | TIMESTAMPTZ | NULL | Sau 3 lần sai |
| last_changed_at | TIMESTAMPTZ | | |

**Owner:** `wallet-service`

### B.6 `wallet_limits`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| user_id | UUID | PK FK users(id) | |
| kyc_level | ENUM | NOT NULL | |
| daily_max | DECIMAL(20,4) | | |
| monthly_max | DECIMAL(20,4) | | |
| per_tx_max | DECIMAL(20,4) | | |
| balance_max | DECIMAL(20,4) | | |
| updated_at | TIMESTAMPTZ | | |

Hot lookup khi mọi giao dịch.

### B.7 `bank_account_links`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| bank_code | VARCHAR(20) | NOT NULL | VCB / TCB / ... |
| account_number_masked | VARCHAR(20) | 🔒 | Hiện 4 số cuối |
| account_number_token | VARCHAR(255) | UNIQUE 🔒 | Token từ partner |
| account_name | VARCHAR(255) | 🔒 | |
| verified | BOOLEAN | DEFAULT false | Sau micro-deposit / API check |
| primary | BOOLEAN | DEFAULT false | |
| linked_at | TIMESTAMPTZ | | |

**Owner:** `bank-link-service` · **PII:** Yes

### B.8 `card_tokens`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| psp_provider | VARCHAR(50) | NOT NULL | VNPAY / NAPAS |
| token | VARCHAR(255) | UNIQUE NOT NULL 🔒 | Token từ PSP — KHÔNG phải PAN |
| brand | VARCHAR(20) | | VISA / MASTER / JCB / NAPAS |
| last4 | CHAR(4) | | Chỉ 4 số cuối |
| exp_month | SMALLINT | | |
| exp_year | SMALLINT | | |
| holder_name | VARCHAR(255) | 🔒 | |
| status | ENUM | | ACTIVE / EXPIRED / REMOVED |

**Owner:** `card-service` · **PCI scope** — service riêng, audit độc lập

### B.9 `payment_intents`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK users(id) NOT NULL ✶ | |
| amount | DECIMAL(20,4) | NOT NULL | |
| currency | CHAR(3) | NOT NULL | |
| purpose | ENUM | NOT NULL | TOPUP / ORDER_PAY / WITHDRAW |
| status | ENUM | NOT NULL ✶ | CREATED / PENDING / AUTHORIZED / CAPTURED / FAILED / REFUNDED |
| method | ENUM | | WALLET / CARD / BANK / COD |
| card_token_id | UUID | FK card_tokens(id) NULL | |
| bank_link_id | UUID | FK bank_account_links(id) NULL | |
| psp_provider | VARCHAR(50) | | |
| psp_intent_ref | VARCHAR(255) | ✶ | Mã PSP |
| ref_type | VARCHAR(50) | | ORDER / TRIP |
| ref_id | VARCHAR(100) | ✶ | |
| idempotency_key | VARCHAR(255) | UNIQUE NULL | |
| expires_at | TIMESTAMPTZ | | |

**Owner:** `payment-service`

### B.10 `topups`, `withdrawals`, `transfers` (chuyên biệt hóa)

Mỗi bảng có FK đến `transactions(id)` và metadata riêng:

**`topups`**

| Field | Type | Mô tả |
|---|---|---|
| transaction_id | UUID PK FK transactions | |
| source | ENUM | CARD / VIETQR / BANK_CONNECT |
| psp_intent_ref | VARCHAR(255) | |
| net_amount | DECIMAL(20,4) | Sau fee |

**`withdrawals`**

| Field | Type | Mô tả |
|---|---|---|
| transaction_id | UUID PK FK transactions | |
| bank_link_id | UUID FK bank_account_links | |
| net_amount | DECIMAL(20,4) | Sau fee |
| eta_at | TIMESTAMPTZ | Khi tới NH |

**`transfers`** (P2P)

| Field | Type | Mô tả |
|---|---|---|
| transaction_id | UUID PK FK transactions | |
| sender_user_id | UUID | |
| recipient_user_id | UUID | |
| message | VARCHAR(255) | Lời nhắn |
| fee_amount | DECIMAL(20,4) | |

### B.11 `refunds`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| original_tx_id | UUID | FK transactions(id) NOT NULL ✶ | |
| reverse_tx_id | UUID | FK transactions(id) NOT NULL | TX đối ứng |
| amount | DECIMAL(20,4) | NOT NULL | |
| reason | VARCHAR(255) | | |
| initiated_by_user_id | UUID | | |
| status | ENUM | | PENDING / EXECUTED / FAILED |

### B.12 `settlement_batches` & `settlement_items`

```
settlement_batches(
  id UUID PK,
  merchant_id UUID FK ✶,
  period_date DATE,
  total_gross DECIMAL(20,4),
  total_fee DECIMAL(20,4),
  total_payout DECIMAL(20,4),
  status ENUM(PENDING/SENT/CONFIRMED/FAILED),
  bank_ref VARCHAR(255),
  created_at TIMESTAMPTZ
)
settlement_items(
  id UUID PK,
  batch_id UUID FK ✶,
  source_tx_id UUID FK transactions,
  gross DECIMAL(20,4),
  fee DECIMAL(20,4),
  net DECIMAL(20,4)
)
```

**Owner:** `settlement-service`

### B.13 `reconciliation_records`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| reconcile_date | DATE | NOT NULL ✶ | |
| provider | VARCHAR(50) | NOT NULL | VNPAY / NAPAS |
| external_ref | VARCHAR(255) | ✶ | |
| internal_tx_id | UUID | NULL ✶ | |
| amount_external | DECIMAL(20,4) | | |
| amount_internal | DECIMAL(20,4) | | |
| classification | ENUM | NOT NULL | MATCHED / INTERNAL_ONLY / EXTERNAL_ONLY / AMOUNT_MISMATCH |
| resolved | BOOLEAN | DEFAULT false | |
| resolved_by | UUID | | Admin user |
| resolved_at | TIMESTAMPTZ | | |

**Owner:** `reconciliation-service`

### B.14 `fraud_rules`, `fraud_cases`

```
fraud_rules(
  id UUID PK,
  code VARCHAR UNIQUE, -- "VELOCITY_P2P_HIGH"
  description TEXT,
  expression JSONB, -- DSL
  action ENUM(FLAG/HOLD/REJECT/STEP_UP),
  enabled BOOLEAN,
  priority INT
)
fraud_cases(
  id UUID PK,
  user_id UUID FK ✶,
  triggered_rule_id UUID FK,
  related_tx_id UUID FK transactions NULL,
  status ENUM(OPEN/REVIEWING/CLOSED_LEGIT/CLOSED_FRAUD),
  score NUMERIC,
  meta JSONB,
  created_at TIMESTAMPTZ
)
```

### B.15 ERD — FinTech

```mermaid
erDiagram
    accounts ||--o{ journal_entries : posts
    transactions ||--o{ journal_entries : groups
    accounts }o--|| users : owned_by
    users ||--o{ wallet_pins : has
    users ||--|| wallet_limits : has
    users ||--o{ bank_account_links : links
    users ||--o{ card_tokens : tokenizes
    users ||--o{ payment_intents : initiates
    payment_intents ||--o| transactions : results_in
    transactions ||--o| topups : detail
    transactions ||--o| withdrawals : detail
    transactions ||--o| transfers : detail
    transactions ||--o{ refunds : reverses
    settlement_batches ||--o{ settlement_items : contains
    settlement_items }o--|| transactions : sourced_from
    reconciliation_records }o--o| transactions : matches
    fraud_cases }o--|| users : about
    fraud_cases }o--|| fraud_rules : triggered_by
```

---

## C. Marketplace

### C.1 `categories`

```
categories(id UUID PK, parent_id UUID FK self NULL, name VARCHAR, slug VARCHAR UNIQUE, sort_order INT, active BOOLEAN)
```

### C.2 `brands`

```
brands(id UUID PK, name VARCHAR UNIQUE, logo_url TEXT, verified BOOLEAN)
```

### C.3 `products`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| seller_id | UUID | FK sellers(id) NOT NULL ✶ | |
| category_id | UUID | FK categories(id) NOT NULL ✶ | |
| brand_id | UUID | FK brands(id) NULL | |
| title | VARCHAR(255) | NOT NULL | |
| slug | VARCHAR(255) | UNIQUE ✶ | |
| description | TEXT | | |
| attributes | JSONB | | Tự do, vd `{material:"cotton"}` |
| base_price | DECIMAL(15,2) | NOT NULL | |
| status | ENUM | NOT NULL ✶ | DRAFT / PENDING_REVIEW / PUBLISHED / SUSPENDED |
| approved_at | TIMESTAMPTZ | | |

**Owner:** `catalog-service` · **Storage:** MongoDB (variant schema) hoặc Postgres JSONB · **Cardinality (Y2):** ~50M

### C.4 `product_variants` — SKU

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | SKU id |
| product_id | UUID | FK products(id) NOT NULL ✶ | |
| sku_code | VARCHAR(100) | UNIQUE ✶ | Mã nội bộ |
| variant_name | VARCHAR(255) | | "Đen / M" |
| attributes | JSONB | | `{color:"black", size:"M"}` |
| price | DECIMAL(15,2) | NOT NULL | |
| weight_g | INT | | Cho shipping |
| barcode | VARCHAR(50) | | |
| status | ENUM | | ACTIVE / INACTIVE |

### C.5 `product_images`

```
product_images(id UUID PK, product_id UUID FK ✶, variant_id UUID FK NULL, url TEXT, sort_order INT, alt VARCHAR)
```

### C.6 `warehouses`

```
warehouses(id UUID PK, seller_id UUID FK ✶, name VARCHAR, address_id UUID FK addresses, active BOOLEAN)
```

### C.7 `inventories`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| variant_id | UUID | PK part FK product_variants | |
| warehouse_id | UUID | PK part FK warehouses | |
| on_hand | INT | NOT NULL DEFAULT 0 CHECK ≥ 0 | Tồn vật lý |
| reserved | INT | NOT NULL DEFAULT 0 | Đã giữ chỗ |
| available | INT | GENERATED (on_hand - reserved) | |
| reorder_point | INT | | |

**Owner:** `inventory-service` · Lock pessimistic khi reserve

### C.8 `inventory_reservations`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| variant_id | UUID | FK ✶ | |
| warehouse_id | UUID | FK | |
| order_id | UUID | NULL ✶ | NULL trong cart hold |
| cart_id | UUID | NULL | |
| qty | INT | NOT NULL | |
| expires_at | TIMESTAMPTZ | NOT NULL ✶ | TTL 15 phút |
| status | ENUM | | HELD / CONFIRMED / RELEASED / EXPIRED |

### C.9 `carts`, `cart_items`

```
carts(
  id UUID PK,
  user_id UUID FK ✶,
  status ENUM(ACTIVE/ABANDONED/CONVERTED),
  expires_at TIMESTAMPTZ -- soft TTL trong Redis
)
cart_items(
  id UUID PK,
  cart_id UUID FK ✶,
  variant_id UUID FK ✶,
  seller_id UUID FK, -- denormalize cho split order
  qty INT NOT NULL,
  price_snapshot DECIMAL(15,2), -- giá lúc add
  added_at TIMESTAMPTZ
)
```

**Storage:** Redis (hot) + Postgres (persistent cho user logged in)

### C.10 `orders` — Quan trọng ⭐

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| user_id | UUID | FK ✶ | |
| seller_id | UUID | FK ✶ | 1 order/seller (split) |
| status | ENUM | NOT NULL ✶ | DRAFT / PENDING_CONFIRM / CONFIRMED / PACKED / PICKED_UP / IN_TRANSIT / DELIVERED / COMPLETED / CANCELLED / RETURN_IN_PROGRESS / REFUNDED |
| address_id | UUID | FK addresses(id) NOT NULL | |
| address_snapshot | JSONB | NOT NULL | Snapshot tránh edit sau |
| subtotal | DECIMAL(15,2) | | |
| shipping_fee | DECIMAL(15,2) | | |
| voucher_discount | DECIMAL(15,2) | DEFAULT 0 | |
| platform_fee | DECIMAL(15,2) | DEFAULT 0 | |
| total | DECIMAL(15,2) | NOT NULL | |
| currency | CHAR(3) | DEFAULT 'VND' | |
| payment_method | ENUM | NOT NULL | WALLET / CARD / BANK / COD |
| payment_intent_id | UUID | FK payment_intents NULL ✶ | |
| voucher_codes | TEXT[] | | |
| placed_at | TIMESTAMPTZ | | |
| confirmed_at | TIMESTAMPTZ | | |
| delivered_at | TIMESTAMPTZ | | |
| cancellation_reason | VARCHAR(255) | | |
| meta | JSONB | | |

**Owner:** `order-mp-service` · **Cardinality (Y2):** ~500M

### C.11 `order_items`

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| id | UUID | PK | |
| order_id | UUID | FK ✶ | |
| variant_id | UUID | FK | |
| product_snapshot | JSONB | NOT NULL | Title, attribute lúc đặt |
| qty | INT | NOT NULL | |
| unit_price | DECIMAL(15,2) | NOT NULL | |
| line_total | DECIMAL(15,2) | NOT NULL | |

### C.12 `order_status_history`

```
order_status_history(
  id BIGSERIAL PK,
  order_id UUID FK ✶,
  from_status ENUM,
  to_status ENUM,
  changed_by UUID, -- user/seller/system
  changed_at TIMESTAMPTZ,
  reason VARCHAR
)
```

Append-only audit log.

### C.13 `sellers`, `seller_kyb`

```
sellers(
  id UUID PK,
  owner_user_id UUID FK users ✶,
  type ENUM(INDIVIDUAL/HOUSEHOLD/COMPANY),
  shop_name VARCHAR UNIQUE,
  description TEXT,
  status ENUM(PENDING/ACTIVE/SUSPENDED),
  rating_avg NUMERIC(3,2),
  rating_count INT,
  created_at TIMESTAMPTZ
)
seller_kyb(
  seller_id UUID PK FK sellers,
  business_license_no VARCHAR 🔒,
  business_license_url TEXT 🔒,
  tax_code VARCHAR 🔒,
  bank_link_id UUID FK bank_account_links, -- payout account
  approved_at TIMESTAMPTZ,
  reviewer_id UUID
)
```

### C.14 `shipments`, `shipment_events`

```
shipments(
  id UUID PK,
  order_id UUID FK ✶,
  carrier VARCHAR, -- "internal" (Delivery domain) hoặc "GHN", "GHTK"
  tracking_no VARCHAR UNIQUE ✶,
  status ENUM(CREATED/PICKED_UP/IN_TRANSIT/DELIVERED/RETURNED),
  pickup_address_snapshot JSONB,
  delivery_address_snapshot JSONB,
  shipped_at TIMESTAMPTZ,
  delivered_at TIMESTAMPTZ
)
shipment_events(
  id BIGSERIAL PK,
  shipment_id UUID FK ✶,
  event_type VARCHAR, -- "ARRIVED_HUB"
  description TEXT,
  occurred_at TIMESTAMPTZ ✶
)
```

### C.15 `reviews`, `qna`

```
reviews(
  id UUID PK,
  order_item_id UUID FK ✶,
  user_id UUID FK,
  product_id UUID FK ✶,
  rating SMALLINT CHECK 1..5,
  comment TEXT,
  media_urls TEXT[],
  status ENUM(PUBLISHED/HIDDEN/REPORTED),
  created_at TIMESTAMPTZ
)
qna(
  id UUID PK,
  product_id UUID FK ✶,
  asker_user_id UUID FK,
  question TEXT,
  answer TEXT,
  answered_by_user_id UUID FK,
  answered_at TIMESTAMPTZ
)
```

### C.16 `return_requests`, `return_items`

```
return_requests(
  id UUID PK,
  order_id UUID FK ✶,
  user_id UUID FK,
  reason ENUM(WRONG_ITEM/DAMAGED/NOT_AS_DESCRIBED/OTHER),
  description TEXT,
  evidence_urls TEXT[],
  status ENUM(PENDING_REVIEW/APPROVED/REJECTED/PICKED_UP/RECEIVED/REFUNDED),
  resolution ENUM(REFUND/EXCHANGE/REPAIR),
  refund_tx_id UUID FK transactions NULL,
  created_at TIMESTAMPTZ,
  resolved_at TIMESTAMPTZ
)
return_items(
  id UUID PK,
  return_request_id UUID FK ✶,
  order_item_id UUID FK,
  qty INT,
  reason_detail VARCHAR
)
```

### C.17 `flash_sales`, `bundles`

```
flash_sales(id UUID PK, name VARCHAR, start_at TIMESTAMPTZ, end_at TIMESTAMPTZ, status ENUM)
flash_sale_items(flash_sale_id FK, variant_id FK, discount_price DECIMAL, quota INT, sold INT, PK(flash_sale_id, variant_id))
bundles(id UUID PK, name VARCHAR, bundle_price DECIMAL, active BOOLEAN)
bundle_items(bundle_id FK, variant_id FK, qty INT, PK composite)
```

### C.18 ERD — Marketplace (rút gọn)

```mermaid
erDiagram
    sellers ||--o{ products : sells
    categories ||--o{ products : classifies
    brands ||--o{ products : owns
    products ||--o{ product_variants : has
    products ||--o{ product_images : has
    sellers ||--o{ warehouses : operates
    product_variants ||--o{ inventories : stocked_in
    warehouses ||--o{ inventories : stores
    inventories ||--o{ inventory_reservations : reserved_by
    users ||--o{ carts : owns
    carts ||--o{ cart_items : contains
    users ||--o{ orders : places
    sellers ||--o{ orders : fulfills
    orders ||--o{ order_items : contains
    orders ||--o{ order_status_history : tracked_by
    orders ||--o{ shipments : ships
    shipments ||--o{ shipment_events : has
    orders ||--o{ return_requests : refunded_by
    return_requests ||--o{ return_items : contains
    order_items ||--o{ reviews : reviewed_by
    products ||--o{ reviews : rated
    products ||--o{ qna : asked
    sellers ||--|| seller_kyb : verified_by
```

---

## D. Delivery

### D.1 `drivers`, `driver_documents`, `vehicles`

```
drivers(
  id UUID PK,
  user_id UUID FK users UNIQUE ✶,
  status ENUM(ONLINE/OFFLINE/BREAK/SUSPENDED),
  current_lat DECIMAL(9,6),
  current_lng DECIMAL(9,6),
  current_zone_id UUID FK zones NULL,
  vehicle_id UUID FK vehicles NULL,
  rating_avg NUMERIC(3,2),
  rating_count INT,
  acceptance_rate NUMERIC(5,2),
  completion_rate NUMERIC(5,2),
  tier ENUM(BRONZE/SILVER/GOLD/PLATINUM),
  approved_at TIMESTAMPTZ
)
driver_documents(
  id UUID PK,
  driver_id UUID FK ✶,
  type ENUM(CCCD/GPLX/VEHICLE_REG/INSURANCE/BACKGROUND_CHECK),
  number VARCHAR 🔒,
  url TEXT 🔒,
  expires_at DATE,
  verified BOOLEAN
)
vehicles(
  id UUID PK,
  driver_id UUID FK ✶,
  type ENUM(BIKE/CAR4/CAR7/VAN),
  plate_number VARCHAR UNIQUE 🔒,
  brand VARCHAR,
  model VARCHAR,
  color VARCHAR,
  year INT
)
```

**Owner:** `driver-service`

### D.2 `driver_locations` — Time-series ⚠️

| Field | Type | Constraint | Mô tả |
|---|---|---|---|
| driver_id | UUID | PART KEY ✶ | |
| recorded_at | TIMESTAMPTZ | CLUSTER KEY ✶ | |
| lat | DECIMAL(9,6) | NOT NULL | |
| lng | DECIMAL(9,6) | NOT NULL | |
| speed_kmh | NUMERIC(5,2) | | |
| heading_deg | INT | | 0–359 |
| accuracy_m | INT | | |
| zone_id | UUID | | Cache zone tại thời điểm |

**Storage:** Cassandra/ScyllaDB (TTL 30 ngày trên hot) + S3 archive. Hoặc TimescaleDB.
**Owner:** `location-stream-service` · **Cardinality (Y2):** ~50B (10K driver online × 5s × 365 ngày)

> **Index không gian (cho dispatch query):** Redis GEO (`driver:online:zone:<zoneId>`) — không phải bảng SQL.

### D.3 `zones`, `surge_configs`, `fare_configs`

```
zones(
  id UUID PK,
  name VARCHAR,
  polygon GEOGRAPHY(POLYGON), -- PostGIS
  city VARCHAR,
  district VARCHAR,
  active BOOLEAN
)
surge_configs(
  zone_id UUID FK,
  service_type ENUM(FOOD/RIDE_BIKE/RIDE_CAR/PARCEL),
  multiplier NUMERIC(3,2), -- 1.0..2.5
  computed_at TIMESTAMPTZ,
  PK (zone_id, service_type)
)
fare_configs(
  id UUID PK,
  service_type ENUM,
  base_fare DECIMAL,
  per_km DECIMAL,
  per_minute DECIMAL,
  min_fare DECIMAL,
  small_order_fee DECIMAL,
  effective_from TIMESTAMPTZ,
  effective_to TIMESTAMPTZ
)
```

### D.4 `restaurants`, `restaurant_menus`, `menu_items`, `restaurant_hours`

```
restaurants(
  id UUID PK,
  owner_user_id UUID FK ✶,
  name VARCHAR,
  description TEXT,
  cuisine_tags VARCHAR[],
  address_id UUID FK addresses,
  lat DECIMAL(9,6),
  lng DECIMAL(9,6),
  geohash VARCHAR(12) ✶,
  zone_id UUID FK zones,
  status ENUM(PENDING/ACTIVE/SUSPENDED),
  online BOOLEAN, -- toggle realtime
  rating_avg NUMERIC(3,2),
  payout_bank_link_id UUID FK
)
restaurant_menus(
  id UUID PK,
  restaurant_id UUID FK ✶,
  name VARCHAR, -- "Sáng" / "Trưa"
  active BOOLEAN
)
menu_items(
  id UUID PK,
  menu_id UUID FK ✶,
  name VARCHAR,
  description TEXT,
  price DECIMAL,
  image_url TEXT,
  available BOOLEAN, -- out-of-stock toggle
  sort_order INT
)
restaurant_hours(
  id UUID PK,
  restaurant_id UUID FK ✶,
  day_of_week SMALLINT, -- 0..6
  open_time TIME,
  close_time TIME
)
```

### D.5 `food_orders`, `food_order_items`

```
food_orders(
  id UUID PK,
  customer_user_id UUID FK ✶,
  restaurant_id UUID FK ✶,
  driver_id UUID FK NULL ✶,
  status ENUM(WAITING_RESTAURANT/PREPARING/READY/IN_TRANSIT/COMPLETED/CANCELLED),
  delivery_address_id UUID FK,
  delivery_lat DECIMAL(9,6),
  delivery_lng DECIMAL(9,6),
  subtotal DECIMAL,
  delivery_fee DECIMAL,
  surge_multiplier NUMERIC(3,2),
  voucher_discount DECIMAL,
  total DECIMAL,
  payment_method ENUM(WALLET/CARD/COD),
  payment_intent_id UUID FK NULL,
  placed_at TIMESTAMPTZ,
  ready_at TIMESTAMPTZ,
  delivered_at TIMESTAMPTZ
)
food_order_items(
  id UUID PK,
  food_order_id UUID FK ✶,
  menu_item_id UUID FK,
  item_snapshot JSONB,
  qty INT,
  unit_price DECIMAL,
  options JSONB -- topping, ghi chú
)
```

### D.6 `ride_quotes`, `ride_trips`

```
ride_quotes(
  id UUID PK,
  customer_user_id UUID FK,
  pickup_lat DECIMAL(9,6),
  pickup_lng DECIMAL(9,6),
  drop_lat DECIMAL(9,6),
  drop_lng DECIMAL(9,6),
  distance_km NUMERIC,
  eta_min INT,
  service_type ENUM,
  base_fare DECIMAL,
  surge_multiplier NUMERIC,
  final_fare DECIMAL,
  expires_at TIMESTAMPTZ
)
ride_trips(
  id UUID PK,
  quote_id UUID FK NULL,
  customer_user_id UUID FK ✶,
  driver_id UUID FK NULL ✶,
  service_type ENUM(RIDE_BIKE/RIDE_CAR4/RIDE_CAR7),
  status ENUM(REQUESTED/DRIVER_ASSIGNED/DRIVER_ARRIVING/WAITING_CUSTOMER/ON_TRIP/COMPLETED/CANCELLED/NO_DRIVER),
  pickup_lat, pickup_lng, drop_lat, drop_lng,
  actual_distance_km NUMERIC,
  actual_duration_min INT,
  fare_amount DECIMAL,
  tip_amount DECIMAL,
  payment_intent_id UUID FK,
  requested_at TIMESTAMPTZ,
  assigned_at TIMESTAMPTZ,
  started_at TIMESTAMPTZ,
  completed_at TIMESTAMPTZ
)
```

### D.7 `parcel_deliveries`

```
parcel_deliveries(
  id UUID PK,
  sender_user_id UUID FK ✶,
  recipient_name VARCHAR 🔒,
  recipient_phone VARCHAR 🔒,
  driver_id UUID FK NULL,
  status ENUM,
  pickup_address_id UUID,
  drop_address_id UUID,
  weight_kg NUMERIC,
  declared_value DECIMAL,
  fee DECIMAL,
  payment_intent_id UUID FK,
  cod_amount DECIMAL NULL,
  created_at TIMESTAMPTZ
)
```

### D.8 `dispatch_offers`, `dispatch_assignments`

```
dispatch_offers(
  id UUID PK,
  trip_or_order_id UUID,
  trip_or_order_type ENUM(FOOD/RIDE/PARCEL),
  driver_id UUID FK ✶,
  score NUMERIC,
  rank INT, -- candidate order
  offered_at TIMESTAMPTZ,
  expires_at TIMESTAMPTZ,
  responded_at TIMESTAMPTZ,
  response ENUM(ACCEPTED/REJECTED/TIMEOUT)
)
dispatch_assignments(
  id UUID PK,
  trip_or_order_id UUID,
  driver_id UUID FK,
  assigned_at TIMESTAMPTZ,
  released_at TIMESTAMPTZ -- nếu reassign
)
```

### D.9 `tips`, `driver_ratings`, `restaurant_ratings`

```
tips(
  id UUID PK,
  trip_or_order_id UUID,
  user_id UUID FK,
  driver_id UUID FK,
  amount DECIMAL,
  tx_id UUID FK transactions
)
driver_ratings(
  id UUID PK,
  trip_or_order_id UUID,
  user_id UUID FK,
  driver_id UUID FK ✶,
  rating SMALLINT CHECK 1..5,
  comment TEXT,
  created_at TIMESTAMPTZ
)
restaurant_ratings(
  id UUID PK,
  food_order_id UUID FK,
  user_id UUID FK,
  restaurant_id UUID FK ✶,
  rating SMALLINT,
  comment TEXT
)
```

### D.10 ERD — Delivery (rút gọn)

```mermaid
erDiagram
    users ||--o{ drivers : becomes
    drivers ||--o{ driver_documents : has
    drivers ||--o{ vehicles : drives
    drivers ||--o{ driver_locations : streams
    zones ||--o{ surge_configs : configured
    restaurants ||--o{ restaurant_menus : has
    restaurant_menus ||--o{ menu_items : contains
    restaurants ||--o{ restaurant_hours : opens
    users ||--o{ food_orders : places
    restaurants ||--o{ food_orders : fulfills
    drivers ||--o{ food_orders : delivers
    food_orders ||--o{ food_order_items : contains
    users ||--o{ ride_trips : books
    drivers ||--o{ ride_trips : drives
    ride_quotes ||--o| ride_trips : converts
    users ||--o{ parcel_deliveries : sends
    drivers ||--o{ parcel_deliveries : delivers
    dispatch_offers }o--|| drivers : offered_to
    dispatch_assignments }o--|| drivers : assigned_to
    users ||--o{ tips : gives
    drivers ||--o{ driver_ratings : receives
    restaurants ||--o{ restaurant_ratings : receives
```

---

## E. Cross-domain shared

### E.1 `loyalty_accounts`, `loyalty_transactions`

```
loyalty_accounts(
  user_id UUID PK FK users,
  balance INT, -- derived snapshot
  lifetime_earned INT,
  tier ENUM(BRONZE/SILVER/GOLD/PLATINUM),
  tier_expires_at TIMESTAMPTZ
)
loyalty_transactions( -- APPEND-ONLY mini-ledger
  id BIGSERIAL PK,
  user_id UUID FK ✶,
  direction ENUM(EARN/REDEEM/EXPIRE/ADJUST),
  amount INT,
  source ENUM(MP_ORDER/DL_FOOD/DL_RIDE/FT_PAY/REFERRAL/TOPUP_FIRST/ADMIN),
  ref_type VARCHAR,
  ref_id VARCHAR ✶,
  occurred_at TIMESTAMPTZ,
  expires_at TIMESTAMPTZ NULL
)
membership_tiers(
  code ENUM PK,
  name VARCHAR,
  threshold_spending DECIMAL, -- chi tiêu 6 tháng để đạt
  perks JSONB
)
```

### E.2 `vouchers`, `voucher_conditions`, `voucher_redemptions`

```
vouchers(
  id UUID PK,
  code VARCHAR UNIQUE NULL ✶, -- NULL nếu auto-issued
  name VARCHAR,
  description TEXT,
  target_domain ENUM(MP/DL_FOOD/DL_RIDE/FT/ALL),
  benefit_type ENUM(FLAT/PERCENT/FREE_SHIP/CASHBACK),
  benefit_value NUMERIC,
  max_discount DECIMAL, -- cap với percent
  condition JSONB, -- DSL: {min_order, first_time, seller_id, time_of_day, ...}
  quota_global INT,
  quota_per_user INT,
  quota_per_day INT,
  used_global INT DEFAULT 0,
  funding_source ENUM(PLATFORM/SELLER/PARTNER),
  funder_id UUID NULL, -- seller_id / partner_id
  valid_from TIMESTAMPTZ,
  valid_to TIMESTAMPTZ,
  status ENUM(ACTIVE/PAUSED/EXPIRED),
  created_at TIMESTAMPTZ
)
voucher_redemptions(
  id UUID PK,
  voucher_id UUID FK ✶,
  user_id UUID FK ✶,
  order_or_trip_id UUID,
  domain ENUM,
  discount_applied DECIMAL,
  redeemed_at TIMESTAMPTZ ✶,
  reverted_at TIMESTAMPTZ NULL -- nếu order cancel
)
```

### E.3 `referrals`, `referral_codes`

```
referral_codes(
  user_id UUID PK FK users,
  code VARCHAR UNIQUE ✶,
  created_at TIMESTAMPTZ
)
referrals(
  id UUID PK,
  referrer_user_id UUID FK ✶,
  referee_user_id UUID FK ✶,
  code_used VARCHAR,
  status ENUM(PENDING/QUALIFIED/REWARDED/REJECTED),
  qualified_at TIMESTAMPTZ NULL,
  reward_tx_id UUID FK transactions NULL,
  device_fp_hash VARCHAR, -- anti-abuse
  ip_hash VARCHAR,
  created_at TIMESTAMPTZ
)
```

### E.4 `notifications`, `notification_templates`

```
notification_templates(
  id UUID PK,
  code VARCHAR UNIQUE, -- "ORDER_PLACED"
  channel ENUM(PUSH/SMS/EMAIL/IN_APP/ZALO),
  locale VARCHAR,
  title_template TEXT,
  body_template TEXT,
  variables TEXT[] -- ["orderId", "total"]
)
notifications(
  id UUID PK,
  user_id UUID FK ✶,
  template_id UUID FK,
  channel ENUM,
  status ENUM(QUEUED/SENT/DELIVERED/FAILED/CLICKED),
  title TEXT,
  body TEXT,
  payload JSONB,
  sent_at TIMESTAMPTZ,
  delivered_at TIMESTAMPTZ,
  clicked_at TIMESTAMPTZ
)
```

### E.5 `universal_activity_events` (read model)

Lưu trong Kafka topic `super.activity.v1` (retention 90 ngày); replicate sang Data Lake. Schema:

```
{
  "event_id": "uuid",
  "event_type": "ORDER_COMPLETED|TRIP_COMPLETED|PAYMENT_CAPTURED|...",
  "occurred_at": "ISO8601",
  "user_id": "uuid",
  "domain": "MARKETPLACE|DELIVERY_FOOD|DELIVERY_RIDE|FINTECH",
  "amount": {"value": 0, "currency": "VND"},
  "context": {"order_id":"...", "seller_id":"...", "merchant_id":"...", "device":"...", "location":{"lat":0,"lng":0}},
  "trace_id": "..."
}
```

**Owner:** mọi domain publish · **Storage:** Kafka + S3 archive · **Consumer:** loyalty, voucher, recommendation, risk, analytics

### E.6 `support_tickets`, `support_messages`

```
support_tickets(
  id UUID PK,
  user_id UUID FK ✶,
  subject VARCHAR,
  category ENUM(PAYMENT/ORDER/DELIVERY/ACCOUNT/OTHER),
  priority ENUM(P0/P1/P2),
  status ENUM(OPEN/PENDING_USER/PENDING_AGENT/RESOLVED/CLOSED),
  related_ref_type VARCHAR, -- ORDER / TRIP / TX
  related_ref_id VARCHAR,
  assigned_agent_id UUID NULL,
  sla_first_response_at TIMESTAMPTZ,
  sla_resolution_at TIMESTAMPTZ,
  resolved_at TIMESTAMPTZ
)
support_messages(
  id BIGSERIAL PK,
  ticket_id UUID FK ✶,
  sender_type ENUM(USER/AGENT/BOT/SYSTEM),
  sender_id UUID,
  body TEXT,
  attachments TEXT[],
  created_at TIMESTAMPTZ ✶
)
```

### E.7 ERD — Cross-cutting (rút gọn)

```mermaid
erDiagram
    users ||--|| loyalty_accounts : owns
    users ||--o{ loyalty_transactions : earns
    membership_tiers ||--o{ loyalty_accounts : tier
    vouchers ||--o{ voucher_redemptions : redeemed_via
    users ||--o{ voucher_redemptions : redeems
    users ||--|| referral_codes : has
    users ||--o{ referrals : refers
    notification_templates ||--o{ notifications : instantiated
    users ||--o{ notifications : receives
    users ||--o{ support_tickets : opens
    support_tickets ||--o{ support_messages : contains
```

---

## F. Matrix cardinality + storage (overview)

| Entity nhóm | Year 2 row | Storage chính | Lý do |
|---|---|---|---|
| users / profiles / addresses | 5M / 5M / 10M | Postgres | Transactional |
| sessions | 100M rolling | Postgres + Redis | TTL |
| kyc_records | 6M | Postgres + S3 | PII heavy |
| accounts | 10M | Postgres | Static-ish |
| transactions | 1B+ | Postgres partition theo tháng | Hot 90 ngày |
| journal_entries | 2B+ | Postgres partition + archive S3 | Append-only |
| products / variants | 50M / 200M | MongoDB hoặc Postgres JSONB | Schema linh hoạt |
| inventories | 200M | Postgres | ACID reserve |
| orders / order_items | 500M / 1.5B | Postgres partition | — |
| food_orders | 200M | Postgres partition | — |
| ride_trips | 300M | Postgres partition | — |
| driver_locations | 50B | Cassandra/Scylla | Time-series ghi nặng |
| loyalty_transactions | 5B | Postgres partition + archive | Mini-ledger |
| notifications | 10B | Postgres partition 30 ngày + archive | High volume |
| universal_activity_events | 20B+ | Kafka + S3/Data Lake | Stream |

---

## G. Cross-reference matrix Entity ↔ Business Requirement

| Entity | BR-IDs liên quan | Use Case chính |
|---|---|---|
| users, sessions | BR-COR-01, 02 | UC-X-01, 02 |
| kyc_records | BR-COR-05, BR-FT-15 | UC-FT-02 |
| accounts, journal_entries, transactions | BR-FT-01..15 | UC-FT-04..14 |
| card_tokens | BR-FT-11 | UC-FT-04 |
| settlement_batches | BR-FT-12, 13 | UC-FT-12 |
| reconciliation_records | BR-FT-12 | UC-FT-13 |
| fraud_cases | BR-FT-14 | UC-FT-05 A2 |
| products, variants, inventories | BR-MP-01..03, 10 | UC-MP-01..05 |
| orders | BR-MP-04..07 | UC-MP-05, 06, 07 |
| return_requests | BR-MP-07 | UC-MP-08 |
| food_orders | BR-DL-01, 04 | UC-DL-01 |
| ride_trips | BR-DL-02 | UC-DL-02 |
| dispatch_offers | BR-DL-05 | UC-DL-22 |
| driver_locations | BR-DL-06 | UC-DL-05 |
| zones, surge_configs | BR-DL-11 | UC-DL-60 |
| loyalty_transactions | BR-COR-07 | UC-X-03 |
| vouchers | BR-COR-08 | UC-X-04 |
| referrals | BR-COR-09 | UC-X-05 |
| notifications | BR-COR-06 | UC-X-07 |
| support_tickets | BR-COR-10 | UC-X-10 |

---

## H. Lưu ý chung

- 🔒 **Mọi field đánh dấu** phải encrypt at-rest (Postgres pgcrypto column-level hoặc TDE) và log access vào audit log.
- ⚠️ **`journal_entries` và `loyalty_transactions`** là **append-only**. Sửa = thêm reversing entry, không UPDATE.
- 📌 **Snapshot fields** (`address_snapshot`, `product_snapshot`, `item_snapshot`) phải giữ nguyên ngay cả khi entity gốc đổi.
- 🔄 **Cross-service reference** không dùng FK SQL; dùng UUID + event consistency (vd `order.user_id` không phải FK ràng buộc, nhưng `user_id` phải tồn tại trong `iam-service`).
- 🗓 **Partition strategy** cho bảng > 100M row: theo tháng (`orders_2026_05`) hoặc theo year-quarter.

---

➡️ **Tiếp theo:** [`../06-api-design/api-catalog.md`](../06-api-design/api-catalog.md) — danh sách API tham chiếu các entity ở đây.
