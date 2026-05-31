# 08 — Database Migrations

> Cách quản lý schema cho ~20 Postgres database + MongoDB + Cassandra + Elasticsearch. Nguyên tắc bất di bất dịch: **mọi thay đổi schema đều phải versioned, audit được, rollback được**.

---

## 1. Tool

### 1.1 Postgres — Flyway

| Tool | Lý do chọn |
|---|---|
| **Flyway** ⭐ | Simple, SQL-first, mature, Spring Boot integration |
| Liquibase | Mạnh hơn (XML/YAML migration, conditional), nhưng phức tạp |

> Phase 1–3 đề xuất Flyway. Phase 4+ chuyển sang Liquibase **chỉ khi** có nhu cầu thật (rollback automated, multi-DB engine).

### 1.2 MongoDB — `migrate-mongo`

Node-based, JS migration script. Phù hợp `catalog-service`.

### 1.3 Cassandra — script + `cqlsh`

Không có Flyway native cho Cassandra. Dùng folder version + script tự chạy lúc deploy.

### 1.4 Elasticsearch — Index Template + Reindex

Mapping change → reindex.

---

## 2. Folder Convention (Postgres + Flyway)

Mỗi service tự quản migration của mình. KHÔNG service A đụng schema service B.

```
services/<service-name>/
└─ src/main/resources/db/migration/
   ├─ V001__init_schema.sql                  ⭐ Versioned migration
   ├─ V002__add_wallet_pin.sql
   ├─ V003__partition_journal_entries.sql
   ├─ V004__add_outbox_table.sql
   ├─ R__seed_default_voucher_templates.sql  ⭐ Repeatable (chạy lại nếu file đổi)
   └─ R__update_search_view.sql
```

### 2.1 Naming

```
V<number>__<description>.sql
R__<description>.sql
```

- `V###` — Versioned. Chạy 1 lần, ghi `flyway_schema_history`.
- `R__` — Repeatable. Chạy lại nếu hash file đổi. Dùng cho view, function, seed.
- `description` — `snake_case`, ngắn gọn (vd `add_kyc_record`, không phải `final_fix_v2`).
- Số version 3 chữ số padding: `V001`, `V002`, ... `V100`. Có thể switch sang YYYYMMDDHHMM nếu nhiều người commit đồng thời (vd `V202605111430__add_field.sql`).

### 2.2 Một file mẫu `V001__init_wallet_schema.sql`

(mô tả nội dung, không viết SQL thực)

- CREATE TABLE `wallet_pins`
- CREATE TABLE `wallet_limits`
- CREATE TABLE `balance_snapshots`
- CREATE INDEX cần thiết
- INSERT seed config nếu có (chỉ với data không thay đổi)

---

## 3. Nguyên tắc Migration

### 3.1 Idempotent

Migration phải chạy lại được không lỗi:
- `CREATE TABLE IF NOT EXISTS`
- `CREATE INDEX IF NOT EXISTS` (Postgres 9.5+)
- `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`
- `INSERT ... ON CONFLICT DO NOTHING`

Lý do: nếu CI fail giữa migration, retry không phá hệ thống.

### 3.2 Backward compatible (cho zero-downtime deploy)

**Quy tắc vàng:** deploy app version N+1 phải chạy được với schema cả V_n và V_(n+1).

→ Breaking change phải chia 2 phase:

| Phase | Migration | App version | Note |
|---|---|---|---|
| 1 | `V010__add_new_col_nullable.sql` | N | App vẫn dùng col cũ |
| 2 | (deploy N+1) | N+1 | App đọc/ghi col mới + col cũ |
| 3 | `V011__backfill_new_col.sql` | N+1 | Backfill data |
| 4 | (deploy N+2) | N+2 | App chỉ dùng col mới |
| 5 | `V012__drop_old_col.sql` | N+2 | Xóa col cũ |

Tối thiểu 3 deploy → 1 breaking change. **Đừng skip.**

### 3.3 Forward-only

KHÔNG có "rollback migration" Flyway:
- Sai → tạo migration mới `V_(n+1)` đảo ngược.
- Lý do: rollback automated làm khó audit + nguy hiểm với data đã thay đổi.

### 3.4 Migration không chứa data lớn

KHÔNG `UPDATE` 100M row trong migration → block deploy.
- Tạo migration thêm column.
- Backfill bằng job riêng (Spring `@Scheduled` hoặc K8s CronJob), chunk 10K row/batch.
- Migration tiếp theo SET NOT NULL.

### 3.5 Lock thận trọng

Postgres DDL chiếm `ACCESS EXCLUSIVE` lock — block mọi query khác.

| Thao tác | Lock | Tránh giờ peak? |
|---|---|---|
| `CREATE INDEX` | (block writes) | ✅ Dùng `CONCURRENTLY` |
| `CREATE INDEX CONCURRENTLY` | Không block writes | OK |
| `ALTER TABLE ADD COLUMN nullable` | Nhanh (no rewrite) | OK |
| `ALTER TABLE ADD COLUMN NOT NULL DEFAULT ...` | Rewrite table | ⚠️ Schedule low-traffic |
| `ALTER TABLE DROP COLUMN` | Nhanh | OK |
| `ALTER TABLE ALTER COLUMN TYPE` | Rewrite (đôi khi) | ⚠️ Test trên copy |

---

## 4. Mỗi service một DB riêng

### 4.1 Quy tắc

| Service | Database name | User DB |
|---|---|---|
| iam-service | `sa_iam` | `sa_iam_user` |
| kyc-service | `sa_kyc` | `sa_kyc_user` |
| wallet-service | `sa_wallet` | `sa_wallet_user` |
| ledger-service | `sa_ledger` | `sa_ledger_user` |
| payment-service | `sa_payment` | `sa_payment_user` |
| ... | ... | ... |

→ ~20 database, **mỗi service 1 user DB riêng** (least privilege).

### 4.2 Cross-service không JOIN

Service A không SELECT bảng của service B. Nếu cần data:
- Gọi gRPC service B (sync, hot path).
- Subscribe event service B publish, build read model (async).
- KHÔNG bao giờ user DB của A có quyền đọc DB của B.

### 4.3 Cluster vs database

| Cách | Pros | Cons |
|---|---|---|
| 1 RDS instance, 20 database | Tiết kiệm $$, dễ ops Phase 1 | Single point of failure |
| Theo domain: 4 RDS (fintech, mp, dl, cross) | Cách ly tốt hơn | Phải ops 4 cluster |
| Mỗi service 1 RDS | Cách ly tuyệt đối | Đắt + 20 cluster |

**Đề xuất:**
- Phase 1: 1 RDS instance, 20 database.
- Phase 4 (scale): tách `sa_ledger` + `sa_wallet` ra cluster riêng (P0 service cần dedicated).
- PCI scope (`sa_card`): tách cluster riêng từ Phase 1 vì compliance.

---

## 5. Chạy migration ở đâu?

### 5.1 3 chiến lược

| Chiến lược | Khi chạy | Pros | Cons |
|---|---|---|---|
| **Trong app startup** (Spring Flyway auto) | Khi app khởi động | Đơn giản | Race condition khi rolling update + lock trên prod |
| **K8s Job riêng** ⭐ | Trước deploy app | Audit, retry, isolate | Phải orchestrate |
| **Manual qua DBA** | Trước deploy | Kiểm soát tuyệt đối | Chậm, không scale |

### 5.2 Khuyến nghị production

- **Phase 1 (dev/staging):** Spring Flyway auto cho dev tốc độ.
- **Phase 1 prod & sau:** K8s Job riêng. Pipeline:
  ```
  1. Deploy migration Job (chạy Flyway, exit 0 nếu OK)
  2. CI gate: Job success?
  3. Deploy app rolling update
  ```

`tools/migration-runner/` là Spring Boot CLI app riêng:
- Có cờ `--service=wallet --target=latest` chỉ chạy migration của 1 service.
- Khi exit 0, dump report ra S3 bucket audit.

---

## 6. Partition Strategy

### 6.1 Tables cần partition

| Bảng | Cardinality Y2 | Partition scheme | Rolling retention |
|---|---|---|---|
| `journal_entries` (ledger) | 2B+ | Theo tháng — declarative Postgres 11+ | Archive S3 sau 12 tháng |
| `transactions` (ledger) | 1B+ | Theo tháng | Archive sau 12 tháng |
| `orders` (MP) | 500M | Theo tháng | Hot 6 tháng |
| `food_orders`, `ride_trips` (DL) | 500M | Theo tháng | Hot 6 tháng |
| `notifications` | 10B | Theo tuần | Drop sau 30 ngày |
| `loyalty_transactions` | 5B | Theo tháng | Archive sau 12 tháng |
| `sessions` | 100M rolling | Theo tuần | Drop sau 90 ngày |
| `order_status_history` | 5B | Theo tháng | Archive sau 12 tháng |

### 6.2 Declarative Partition (Postgres 11+)

```
PARTITION BY RANGE (created_at)
```

Tạo partition theo tháng:
```
CREATE TABLE journal_entries_2026_05 PARTITION OF journal_entries
  FOR VALUES FROM ('2026-05-01') TO ('2026-06-01');
```

Migration `V003__partition_journal_entries.sql` chứa:
- `CREATE TABLE` parent với `PARTITION BY RANGE`
- 12 partition tạo sẵn cho 12 tháng đầu

### 6.3 Cron tạo partition mới

K8s CronJob hằng tháng:
- Tạo partition tháng N+2 (nếu chưa có).
- Drop partition cũ (sau khi đã archive S3).

`pg_partman` extension có thể automate phần này.

### 6.4 Archive

Partition cũ → `pg_dump` → S3 (Parquet) → DROP partition. Audit log toàn bộ.

---

## 7. MongoDB (catalog-service)

### 7.1 Tool

`migrate-mongo` (Node.js):
```
catalog-service/
└─ migrations/
   ├─ 20260501000001-init-collections.js
   ├─ 20260601000001-add-product-variants.js
   └─ 20260615000001-add-validator-schema.js
```

Mỗi file export `up()` và `down()` (down only cho dev).

### 7.2 Schema validation

MongoDB 4+ hỗ trợ JSON Schema validator trên collection. Migration thêm validator dần dần (start `warn`, switch `strict`).

### 7.3 Index

Tạo index sync (block write) khi collection nhỏ. Production lớn → `createIndex` với `background: true` (legacy) hoặc rolling từng node.

---

## 8. Cassandra / ScyllaDB (location-stream-service)

### 8.1 Schema versioned

```
services/location-stream-service/
└─ cassandra/migration/
   ├─ V001__create_keyspace.cql
   ├─ V002__create_driver_locations_table.cql
   └─ V003__alter_compaction_strategy.cql
```

### 8.2 Lưu ý

- Cassandra schema change **blocking trên cluster** vài giây → không chạy peak hour.
- Add column OK; drop column thận trọng (lock).
- TTL set per column family, không phải per row.

### 8.3 Tool

- Cassandra-migration (Java)
- Hoặc shell script với `cqlsh -f`

---

## 9. Elasticsearch (search-service)

### 9.1 Index template + alias

- Mỗi catalog có 1 alias `products_current` trỏ về index versioned `products_v3`.
- Mapping change → tạo `products_v4`, reindex từ `v3` → `v4`, switch alias atomic.
- Zero-downtime.

### 9.2 Reindex script

```
services/search-service/
└─ es/migration/
   ├─ V001-create-products-v1.json
   ├─ V002-add-vi-analyzer-products-v2.json
   └─ V003-add-popularity-field-products-v3.json
```

Mỗi version: index template + reindex script + alias switch.

### 9.3 Lưu ý

- Mapping field type không đổi được sau khi tạo → buộc reindex.
- Reindex 50M document mất vài giờ → schedule.

---

## 10. Seed data

### 10.1 Dev seed

Flyway repeatable migration `R__seed_dev_data.sql`:
- Sample voucher, sample products, test users.
- **Chỉ trong profile `local` và `staging`** — `application-local.yml` `spring.flyway.locations: classpath:db/migration,classpath:db/seed-dev`.

### 10.2 Prod seed

- Category tree, biller catalog (điện, nước, internet), country codes, bank codes.
- KHÔNG qua Flyway — qua Admin API + audit log.
- Lý do: prod data thay đổi (bank đổi tên, biller mới). Migration đóng băng → lệch thực tế.

### 10.3 Reference data

Bảng cố định (vd `membership_tiers`):
- Insert qua repeatable migration `R__seed_membership_tiers.sql`.
- Khi đổi → file đổi → Flyway phát hiện hash khác → re-run.

---

## 11. Rollback strategy

### 11.1 Code rollback (rollback app version)

OK — app backward compat (xem §3.2).

### 11.2 Schema rollback

KHÔNG — forward-only. Cách xử lý:

| Tình huống | Hành động |
|---|---|
| Mới deploy migration, app chưa deploy | Tạo migration mới đảo ngược (drop col, rename back) |
| Migration đã chạy + app đã deploy + có data | Tạo migration backfill ngược + deploy app rollback compatible |
| Migration corrupted data | Restore từ snapshot trước migration (mất data sau snapshot) |

### 11.3 Backup trước migration prod

K8s Job migration:
1. Trigger RDS snapshot (`aws rds create-db-snapshot`).
2. Đợi snapshot complete.
3. Chạy Flyway migrate.
4. Smoke test.
5. Nếu fail → restore snapshot (manual decision).

---

## 12. Migration trong CI/CD

```mermaid
flowchart LR
    A[PR open] --> B[CI: run migration on Testcontainer]
    B --> C[CI: run app + integration test]
    C --> D[PR merge → main]
    D --> E[CD: deploy migration Job staging]
    E --> F[App deploy staging]
    F --> G[Approve to prod]
    G --> H[Snapshot RDS]
    H --> I[Deploy migration Job prod]
    I --> J{Migration success?}
    J -->|Yes| K[App deploy prod canary 10%]
    J -->|No| L[Restore snapshot + investigate]
    K --> M[Monitor 30min]
    M --> N[App deploy 100%]
```

---

## 13. Anti-patterns DB migration

- 🚧 **Chạy `UPDATE` 100M row trong migration** → block deploy.
- 🚧 **`DROP COLUMN` ngay sau khi đổi tên** → app cũ crash.
- 🚧 **Migration share giữa service** → 1 service đụng 2 schema = coupling.
- 🚧 **Skip `CONCURRENTLY` cho CREATE INDEX** → block write 30 phút.
- 🚧 **Migration auto-run trong app startup ở prod** → rolling update sẽ chạy migration N lần đồng thời.
- 🚧 **Test với H2** rồi prod Postgres → dialect khác (`NOW()` vs `CURRENT_TIMESTAMP`).
- 🚧 **Hardcode user DB credentials trong migration** → leak.
- 🚧 **Migration order số trùng** giữa 2 PR merge → Flyway fail.
- 🚧 **Bỏ qua snapshot trước prod migration** → lỡ tay không khôi phục được.
- 🚧 **Migration partition không có cron tạo partition mới** → app fail khi insert dữ liệu tháng mới.

---

## 14. Checkpoint

1. SuperApp có bao nhiêu Postgres database? Mỗi service 1 user DB riêng vì sao?
2. Breaking schema change phải chia mấy phase deploy? Liệt kê các phase.
3. `CREATE INDEX` trên bảng 100M row có lưu ý gì?
4. `journal_entries` partition theo gì? Hot retention bao lâu?
5. Migration ở prod nên chạy ở đâu (app startup / K8s Job / DBA manual)?

**Mini-exercise:**
Bạn cần đổi `users.phone` từ VARCHAR(15) sang VARCHAR(20). Mô tả chuỗi migration + deploy theo nguyên tắc backward compat (xem §3.2). Có cần snapshot không?

---

➡️ **Tiếp theo:** [`03-mobile-skeleton.md`](./03-mobile-skeleton.md) — cấu trúc React Native.
