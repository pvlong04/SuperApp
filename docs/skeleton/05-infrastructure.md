# 05 — Infrastructure (`superapp-infra`)

> Docker Compose cho dev local, Kubernetes + Helm cho prod, Terraform cho cloud, ArgoCD cho GitOps. Tuân thủ **data residency NĐ 53/2022** — PII lưu tại VN.

---

## 1. Cây thư mục root

```
superapp-infra/
├─ README.md
├─ Makefile                       (shortcut: make up, make down, make seed)
├─ .editorconfig
│
├─ docker-compose/                ⭐ Dev local stack
│  ├─ docker-compose.yml          (core: postgres, redis, kafka, ES, MinIO)
│  ├─ docker-compose.observability.yml  (prometheus, grafana, loki, tempo)
│  ├─ docker-compose.fintech.yml  (wallet + ledger + payment cluster)
│  ├─ .env.example
│  └─ init/
│     ├─ postgres-init.sql        (tạo 20 database)
│     └─ kafka-topics.sh
│
├─ helm-charts/                   ⭐ Production K8s
│  ├─ superapp-service/           (generic chart cho mọi service Java)
│  │  ├─ Chart.yaml
│  │  ├─ values.yaml
│  │  ├─ values.schema.json
│  │  └─ templates/
│  │     ├─ deployment.yaml
│  │     ├─ service.yaml
│  │     ├─ configmap.yaml
│  │     ├─ secret-external.yaml  (ExternalSecrets reference)
│  │     ├─ hpa.yaml
│  │     ├─ pdb.yaml
│  │     ├─ networkpolicy.yaml
│  │     ├─ servicemonitor.yaml   (Prometheus)
│  │     ├─ virtualservice.yaml   (Istio)
│  │     └─ destinationrule.yaml
│  ├─ superapp-job/               (migration job chart)
│  ├─ values/                     ⭐ values per service per env
│  │  ├─ wallet-service-staging.yaml
│  │  ├─ wallet-service-prod.yaml
│  │  └─ ... (30 service × 2 env = 60 file)
│  └─ third-party/                (values cho kube-prometheus-stack, ingress, cert-manager)
│
├─ k8s/                           ⭐ Raw manifest (non-chart)
│  ├─ namespaces/
│  │  ├─ sa-fintech.yaml
│  │  ├─ sa-marketplace.yaml
│  │  ├─ sa-delivery.yaml
│  │  ├─ sa-cross.yaml
│  │  ├─ sa-gateway.yaml
│  │  └─ sa-data.yaml
│  ├─ network-policies/
│  │  ├─ default-deny.yaml
│  │  └─ allow-cross-domain.yaml
│  ├─ istio/
│  │  ├─ peer-authentication.yaml  (mTLS strict)
│  │  ├─ gateway.yaml
│  │  └─ telemetry.yaml
│  ├─ cert-manager/
│  │  └─ cluster-issuer.yaml
│  └─ rbac/
│     ├─ service-account.yaml
│     └─ role-bindings.yaml
│
├─ terraform/                     ⭐ Infrastructure as Code
│  ├─ modules/
│  │  ├─ vpc/
│  │  ├─ eks/
│  │  ├─ rds/                     (Postgres)
│  │  ├─ msk/                     (Kafka)
│  │  ├─ elasticache/             (Redis cluster)
│  │  ├─ opensearch/
│  │  ├─ s3/
│  │  ├─ cloudfront/
│  │  ├─ route53/
│  │  ├─ vault/
│  │  └─ iam-roles/
│  ├─ environments/
│  │  ├─ staging/
│  │  │  ├─ main.tf
│  │  │  ├─ variables.tf
│  │  │  └─ terraform.tfvars
│  │  └─ prod/
│  └─ backend.tf                  (S3 + DynamoDB state lock)
│
├─ argocd/                        ⭐ GitOps
│  ├─ projects/
│  │  └─ superapp.yaml
│  ├─ applications/               (Helm release definitions)
│  │  ├─ wallet-service-prod.yaml
│  │  └─ ... (per service per env)
│  └─ app-of-apps/                (1 app deploy nhiều app)
│
├─ scripts/
│  ├─ bootstrap-cluster.sh        (lần đầu setup EKS)
│  ├─ backup-rds.sh
│  ├─ restore-rds.sh
│  ├─ rotate-secrets.sh
│  └─ disaster-recovery.sh
│
└─ .github/workflows/
   ├─ terraform-plan.yml
   ├─ terraform-apply.yml
   ├─ helm-lint.yml
   └─ drift-detection.yml
```

---

## 2. Docker Compose — Dev local

### 2.1 `docker-compose.yml` (core)

Services dựng cho dev:

| Container | Image | Port | Purpose |
|---|---|---|---|
| postgres | postgres:16 | 5432 | 20 database |
| redis | redis:7 | 6379 | Cache, geo, queue |
| kafka | confluentinc/cp-kafka:7.5 | 9092 | Event bus |
| zookeeper | confluentinc/cp-zookeeper:7.5 | 2181 | (deprecated nhưng CP cần) |
| schema-registry | confluentinc/cp-schema-registry:7.5 | 8081 | Avro schema |
| elasticsearch | elastic:8 | 9200 | Search |
| mongo | mongo:7 | 27017 | Catalog |
| cassandra | cassandra:5 | 9042 | Driver location |
| minio | minio/minio | 9000 | S3 emulate |
| mailhog | mailhog | 1025/8025 | Email fake |

`init/postgres-init.sql` tạo 20 database + user riêng.

### 2.2 `docker-compose.observability.yml`

| Container | Purpose |
|---|---|
| prometheus | Metrics scrape |
| grafana | Dashboard |
| loki | Log aggregation |
| promtail | Log shipper |
| tempo | Trace store |
| otel-collector | OTEL receiver |

### 2.3 Workflow dev

```
make up           # docker-compose up cho core + obs
make seed         # tạo schema + sample data
make logs         # tail logs
make down         # cleanup
make reset        # xóa volume → bắt đầu lại
```

Service backend chạy:
- Từ IDE (IntelliJ run) trỏ DB local — nhanh, debug được.
- Hoặc qua container `docker-compose.dev-services.yml` nếu muốn full stack.

---

## 3. Kubernetes — Production

### 3.1 Namespace strategy

```mermaid
flowchart LR
    GW[sa-gateway<br/>4 API gateway]
    FT[sa-fintech<br/>wallet, ledger, payment, kyc, card, ...]
    MP[sa-marketplace<br/>catalog, inventory, order-mp, ...]
    DL[sa-delivery<br/>trip, dispatch, geo, tracking, ...]
    CR[sa-cross<br/>iam, loyalty, voucher, notify, ...]
    DA[sa-data<br/>kafka client jobs, ETL]
    
    GW --> FT
    GW --> MP
    GW --> DL
    GW --> CR
    FT --> DA
    MP --> DA
    DL --> DA
```

| Namespace | Service | RBAC |
|---|---|---|
| `sa-gateway` | 4 API gateway | Public ingress |
| `sa-fintech` | Wallet, ledger, payment, kyc, card, bank-link, settlement, recon, risk | **Restricted** (compliance) |
| `sa-marketplace` | Catalog, inventory, order-mp, cart, search, seller, review, pricing-mp | Standard |
| `sa-delivery` | Trip, dispatch, driver, restaurant, geo, location, tracking, fare | Standard |
| `sa-cross` | IAM, loyalty, voucher, referral, notification, support, cdp | Standard |
| `sa-data` | Kafka Connect, Spark, dbt jobs | Restricted (read-only DB) |

> **Mỗi namespace có:**
> - NetworkPolicy default-deny ingress.
> - Whitelist cross-namespace qua label selector.
> - ResourceQuota giới hạn CPU/Mem.
> - ServiceAccount riêng cho mỗi service.

### 3.2 Helm chart generic `superapp-service`

1 chart dùng cho mọi service Java. Customize qua `values.yaml`:

```yaml
# values-wallet-service-prod.yaml (mô tả nội dung)
image:
  repository: superapp/wallet-service
  tag: 1.2.3

replicaCount: 6                              # P0 ≥ 3 replica
resources:
  requests:
    cpu: 500m
    memory: 1Gi
  limits:
    cpu: 2000m
    memory: 2Gi

hpa:
  enabled: true
  minReplicas: 6
  maxReplicas: 30
  cpuTarget: 70

pdb:
  enabled: true
  minAvailable: 2

env:                                         # ConfigMap
  SPRING_PROFILES_ACTIVE: prod
  KAFKA_BROKERS: kafka.svc.cluster.local:9092

externalSecrets:                             # ExternalSecrets ref Vault
  - name: db-credentials
  - name: jwt-signing-key

service:
  ports:
    - { name: http, port: 8201 }
    - { name: grpc, port: 9201 }
    - { name: management, port: 17201 }

ingress:                                     # qua Istio Gateway
  enabled: false                             # internal only

istio:
  virtualService:
    hosts: [wallet-service.sa-fintech.svc]
    retries: { attempts: 2, perTryTimeout: 1s }
  destinationRule:
    trafficPolicy:
      tls: { mode: ISTIO_MUTUAL }
      connectionPool:
        http: { http2MaxRequests: 1000 }

monitoring:
  serviceMonitor:
    enabled: true
    path: /actuator/prometheus
```

### 3.3 Service Mesh — Istio

| Feature | Setup |
|---|---|
| **mTLS** | `PeerAuthentication` strict mode toàn cluster |
| **Retry** | Default 2 retry, 1s timeout cho service tier P0 |
| **Circuit breaker** | `DestinationRule` outlierDetection |
| **Traffic shift** | Canary 10% → 50% → 100% qua VirtualService weight |
| **Authorization** | `AuthorizationPolicy` allow specific SA → namespace |

### 3.4 Ingress

- **Istio Gateway** (north-south) — TLS termination, route to internal services.
- **Cloudflare** trước Istio — WAF, DDoS, CDN.
- **cert-manager** auto-renew Let's Encrypt cert.

### 3.5 Autoscaling

| Tier | Min | Max | Trigger |
|---|---|---|---|
| P0 (wallet, ledger, payment) | 6 | 30 | CPU 70% hoặc custom metric |
| P1 (order-mp, trip, dispatch) | 4 | 20 | CPU 70% |
| P2 | 2 | 10 | CPU 70% |
| P3 | 1 | 5 | CPU 70% |

Custom metric với KEDA (vd scale dispatch theo Kafka lag).

---

## 4. Terraform

### 4.1 Module + environment split

```
terraform/
├─ modules/                       (reusable)
│  ├─ vpc/                        (VPC, subnet, NAT, IGW)
│  ├─ eks/                        (cluster, node groups, addon)
│  ├─ rds/                        (Postgres multi-AZ + read replica)
│  ├─ msk/                        (Kafka cluster)
│  ├─ elasticache/                (Redis cluster mode)
│  ├─ opensearch/
│  ├─ s3/                         (bucket + lifecycle)
│  ├─ cloudfront/
│  ├─ route53/
│  ├─ vault/
│  └─ iam-roles/                  (IRSA cho service account)
└─ environments/
   ├─ staging/
   │  └─ main.tf                  (compose modules)
   └─ prod/
      └─ main.tf
```

### 4.2 State management

```hcl
# backend.tf
terraform {
  backend "s3" {
    bucket = "superapp-tf-state-prod"
    key    = "infra.tfstate"
    region = "ap-southeast-1"
    dynamodb_table = "tf-state-lock"
    encrypt = true
  }
}
```

State trong S3 với versioning + lock DynamoDB.

### 4.3 Workflow

```mermaid
flowchart LR
    A[PR] --> B[terraform fmt + validate]
    B --> C[terraform plan]
    C --> D[Comment plan vào PR]
    D --> E{Approve?}
    E -->|Yes merge main| F[terraform apply staging auto]
    F --> G[Verify]
    G --> H[Manual approve prod]
    H --> I[terraform apply prod]
```

### 4.4 Drift detection

Cron daily `terraform plan` — nếu có drift (manual change console) → alert.

---

## 5. ArgoCD — GitOps

### 5.1 App-of-apps pattern

```
argocd/
├─ projects/superapp.yaml
├─ app-of-apps/
│  ├─ superapp-staging.yaml       (Application of Applications)
│  └─ superapp-prod.yaml
└─ applications/
   ├─ wallet-service-staging.yaml
   ├─ wallet-service-prod.yaml
   ├─ order-mp-service-staging.yaml
   └─ ... (60 file)
```

ArgoCD watch git → auto-sync khi commit mới.

### 5.2 Sync policy

| Env | Sync mode |
|---|---|
| Staging | Automated, auto-prune, auto-heal |
| Prod | Manual approve (button trong UI) cho release |

### 5.3 Notifications

ArgoCD Notifications → Slack channel `#deployments`:
- Sync success/fail
- Health degraded
- Drift detected

---

## 6. Cloud architecture (AWS Singapore + VN DC)

```mermaid
flowchart TB
    USER[Customer / Driver / Merchant] --> CF[Cloudflare<br/>WAF + DDoS + CDN]
    CF --> ALB[AWS ALB<br/>ap-southeast-1]
    ALB --> ISTIO[Istio Gateway]
    
    ISTIO --> EKS[EKS Cluster<br/>multi-AZ]
    EKS --> RDS[(RDS Postgres<br/>multi-AZ)]
    EKS --> MSK[(MSK Kafka)]
    EKS --> RDS_READ[(Read replicas)]
    EKS --> EC[(ElastiCache Redis)]
    EKS --> OS[(OpenSearch)]
    EKS --> S3[(S3<br/>asset + log)]
    
    EKS -.->|PII data only| VN_DC[VN DC<br/>Viettel/CMC/FPT<br/>Postgres replica]
    
    EKS --> VAULT[Vault / Secrets Manager]
```

### 6.1 Data residency (NĐ 53/2022)

| Entity | Lưu ở | Backup |
|---|---|---|
| `kyc_records` (CCCD, document) | **VN DC** | VN DC + S3 encrypted at SGN (hashed) |
| `users.phone, email` | **VN DC** | VN DC |
| `bank_account_links.account_number` | **VN DC** | VN DC |
| `journal_entries` (chỉ amount/ref, không PII) | SGN | SGN |
| `orders.address_snapshot` | VN DC | VN DC |
| Logs, traces (sanitized — no PII) | SGN | SGN |
| Images (product, avatar) | S3 SGN + CDN global | — |

> Implementation: dùng Postgres logical replication từ SGN → VN DC cho bảng PII. Hoặc tách cluster riêng cho PII service.

### 6.2 Multi-AZ + Multi-region

| Phase | Setup |
|---|---|
| Year 1 | Multi-AZ trong ap-southeast-1 (3 AZ) |
| Year 2 | + Active-passive multi-region (ap-southeast-1 + ap-northeast-1 Tokyo cho DR) |
| Year 3 | + Active-active (mỗi region serve traffic riêng) — phức tạp, chỉ khi cần |

---

## 7. Observability stack

### 7.1 Components

| Trụ | Tool | Helm chart |
|---|---|---|
| Metrics | Prometheus + Grafana | `kube-prometheus-stack` |
| Logs | Loki + Promtail | `grafana/loki-stack` |
| Traces | Tempo + OTEL Collector | `grafana/tempo` + `open-telemetry/opentelemetry-collector` |
| Alerting | Alertmanager → PagerDuty | `kube-prometheus-stack` |
| Front-end RUM | Sentry | SaaS |
| Synthetic | Checkly hoặc Datadog Synthetic | SaaS |

### 7.2 Dashboard chuẩn

Mỗi service auto có:
- Dashboard Grafana (4 RED metric + business metric).
- Alert rule (latency, error rate, saturation).
- Runbook link gắn vào alert.

### 7.3 Log retention

| Loại log | Retention | Storage |
|---|---|---|
| App INFO | 30 ngày | Loki + S3 |
| App ERROR | 90 ngày | Loki + S3 |
| Audit (admin action) | 10 năm | S3 WORM bucket (immutable) |
| Trace | 7 ngày | Tempo |
| Metric | 90 ngày Prometheus + 1 năm S3 (Thanos) | |

---

## 8. Secret management

### 8.1 Stack

- **Vault** self-host (hoặc AWS Secrets Manager).
- **External Secrets Operator** sync Vault → K8s Secret tự động.
- Rotate cron hằng tháng cho DB password.

### 8.2 Path convention

```
superapp/<env>/<service>/<key>
```

Ví dụ:
- `superapp/prod/wallet-service/db-password`
- `superapp/prod/wallet-service/jwt-signing-key`
- `superapp/prod/payment-service/vnpay-secret-key`

### 8.3 RBAC

- Service → Vault qua **IRSA** (IAM Role for Service Account).
- Mỗi service có role chỉ read được prefix `superapp/<env>/<service-name>/`.

---

## 9. DR / BCP

### 9.1 RPO / RTO target (theo `01-business-requirements.md` §4.8)

| Hệ thống | RPO | RTO |
|---|---|---|
| Wallet, Ledger | ≤ 5 phút | ≤ 1h |
| Marketplace Order | ≤ 1h | ≤ 4h |
| Delivery Dispatch | ≤ 1h | ≤ 4h |
| Khác | ≤ 6h | ≤ 24h |

### 9.2 Mechanism

| Layer | Mechanism |
|---|---|
| Postgres | WAL streaming sync replica (RPO ≈ 0) + cross-region async (RPO 5 phút) + PITR (Point-In-Time Recovery) 35 ngày |
| Kafka | Multi-broker replicate factor 3, min in-sync 2 |
| Redis | Cluster mode 3 master 3 replica; sentinel failover |
| Cassandra | RF=3, consistency LOCAL_QUORUM |
| S3 | Cross-region replication |
| K8s | Multi-AZ; cluster backup qua Velero hằng ngày |

### 9.3 Runbook

`scripts/disaster-recovery.sh`:
- Verify replica lag
- Promote read replica → master
- Update DNS / Route53
- Notify users

Tập drill 2 lần / năm.

---

## 10. Cost optimization (gợi ý)

| Layer | Cách |
|---|---|
| EKS | Spot instance cho stateless service (saving 70%) |
| RDS | Reserved Instance 1 năm |
| MSK | Right-size storage; archive cold partition S3 |
| S3 | Lifecycle policy → IA → Glacier sau 90 ngày |
| ElastiCache | Right-size; Phase 4 mới upgrade r-family |
| CloudWatch logs | Export → S3 + giảm retention CloudWatch |
| Cloudflare | Plan Business ban đầu, Enterprise khi cần SLA |

Set up AWS Budget alert > $X/tháng.

---

## 11. Anti-patterns Infrastructure

- 🚧 **Click console** thay vì Terraform → drift, không reproducible.
- 🚧 **Helm chart riêng cho mỗi service** thay vì generic → 30 chart maintenance hell.
- 🚧 **Secret hardcode trong values.yaml** commit git → leak. Bắt buộc ExternalSecrets.
- 🚧 **NetworkPolicy mở hết** → service compromised lan ra cluster.
- 🚧 **Pod chạy as root + privileged** → CVE escalate. Distroless + non-root.
- 🚧 **HPA chỉ CPU 80% target** cho service IO-bound → never scale. Dùng custom metric.
- 🚧 **Không có PDB** → drain node = downtime.
- 🚧 **Quên `topologySpreadConstraints`** → 3 replica cùng 1 AZ.
- 🚧 **Migration job và app cùng deploy** → race chạy migration parallel.
- 🚧 **mTLS PERMISSIVE mặc định** → traffic plain text không bị reject. Phải STRICT.
- 🚧 **PII data ngoài VN** → vi phạm NĐ 53.
- 🚧 **Không có drift detection Terraform** → manual change console không phát hiện.

---

## 12. Checkpoint

1. SuperApp có bao nhiêu K8s namespace? Kể tên + service nào trong mỗi cái.
2. Vì sao dùng Helm chart generic thay vì chart riêng mỗi service?
3. mTLS strict mode setup ở đâu?
4. RPO/RTO cho Wallet là gì? Cơ chế đạt được?
5. NĐ 53/2022 yêu cầu PII ở đâu? Cách hiện thực?

---

➡️ **Tiếp theo:** [`06-cicd.md`](./06-cicd.md) — GitHub Actions pipeline.
