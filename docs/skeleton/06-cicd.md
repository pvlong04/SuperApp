# 06 — CI/CD (GitHub Actions + ArgoCD)

> Pipeline build → test → deploy cho 4 repo. Trunk-based, GitOps, canary release.

---

## 1. Tổng quan

```mermaid
flowchart LR
    DEV[Developer<br/>PR] --> GH[GitHub]
    GH -->|trigger| GA[GitHub Actions]
    GA --> LINT[Lint + Test]
    LINT --> SEC[Security Scan]
    SEC --> BUILD[Build Image]
    BUILD --> REG[Container Registry<br/>ECR]
    REG --> UPDATE[Update Helm values<br/>commit superapp-infra]
    UPDATE --> ARGOCD[ArgoCD watch]
    ARGOCD --> K8S_STG[K8s staging]
    K8S_STG --> APPROVE{Manual approve}
    APPROVE -->|Yes| K8S_PROD_CANARY[K8s prod canary 10%]
    K8S_PROD_CANARY --> MONITOR[Monitor 30min]
    MONITOR --> K8S_PROD_FULL[K8s prod 100%]
```

**Nguyên tắc:**
- Build trên GitHub Actions, deploy qua ArgoCD (GitOps).
- Source of truth deployment = git, không kubectl manual.
- Canary release default cho service P0/P1.

---

## 2. Backend pipeline — `superapp-backend`

### 2.1 File trong repo

```
.github/workflows/
├─ pr.yml                         (mọi PR — lint + test)
├─ main.yml                       (merge main — build + deploy staging)
├─ release.yml                    (tag release — deploy prod)
├─ nightly-integration.yml        (cron daily E2E)
├─ codeql.yml                     (SAST)
├─ dependency-check.yml           (OWASP, Snyk)
└─ reusable/
   ├─ build-service.yml           (reusable workflow)
   └─ deploy-service.yml
```

### 2.2 `pr.yml` outline

Trigger: PR opened/updated.

Job:
1. **Detect changed services** — qua Gradle dependency graph (chỉ build module bị đổi + module dependent).
2. **Setup Java 17** + Gradle cache.
3. **Lint** Spotless check (fail nếu format sai).
4. **Compile** chỉ module đổi.
5. **Unit test** — JUnit + Jacoco coverage report.
6. **Integration test** — Testcontainers (Postgres, Redis, Kafka).
7. **Coverage gate** — fail nếu < threshold service tier.
8. **SAST** — CodeQL.
9. **Dependency scan** — Snyk (block critical).
10. **PR comment** — coverage delta, build time, image size.

Time target: **< 15 phút** cho PR thay đổi 1 service.

### 2.3 `main.yml` outline

Trigger: push main.

Job (kế tiếp `pr.yml` jobs):
11. **Build Docker image** (multi-stage, distroless, layered).
12. **Container scan** — Trivy (block HIGH/CRITICAL).
13. **Push ECR** tag `<service>-<short-sha>` + `<service>-staging-latest`.
14. **Update `superapp-infra`** — bot commit values file mới `image.tag: <sha>` cho staging.
15. **ArgoCD auto-sync** staging.
16. **Smoke test** staging (Postman / Newman / RestAssured).
17. **Notify Slack** kèm link Grafana dashboard.

### 2.4 `release.yml` outline

Trigger: tag `<service>-v1.2.3` push.

Job:
1. **Verify** staging image stable trong 24h.
2. **Tag image** ECR `<service>-prod-1.2.3`.
3. **Update `superapp-infra`** values prod.
4. **ArgoCD prod sync** — **manual approve** (button trong ArgoCD UI).
5. **Canary deploy** 10% qua Istio VirtualService weight.
6. **Monitor 30 phút** — auto check SLO:
   - Error rate < 0.1%
   - p99 latency < SLO
   - No alert P0/P1
7. Nếu pass → bot tăng weight 50% → 100%.
8. Nếu fail → bot rollback weight 0%, alert.

### 2.5 `nightly-integration.yml`

Trigger: cron `0 2 * * *`.

Job:
- Spin Testcontainers cluster.
- Run E2E test suite (full saga, cross-service).
- Coverage report aggregate.
- Slack notify nếu fail.

---

## 3. Mobile pipeline — `superapp-mobile`

### 3.1 Workflow

```
.github/workflows/
├─ pr.yml                         (lint, type check, unit test)
├─ release-customer.yml
├─ release-driver.yml
└─ release-merchant.yml
```

### 3.2 `pr.yml` outline

Job:
1. Setup Node 20 + pnpm.
2. Install deps (turbo cache).
3. **Turbo lint + type-check** (incremental — chỉ check package thay đổi).
4. **Unit test** Jest.
5. **Detox build** (chỉ debug build).
6. **PR comment** với app size delta.

### 3.3 `release-customer.yml`

Trigger: tag `customer-app-v1.2.3`.

Job:
1. **EAS Build** preview profile (TestFlight + Internal Testing).
2. **Detox E2E** trên emulator (smoke test).
3. **Upload TestFlight** + Internal Testing.
4. **Notify QA** Slack.

Sau khi QA verify:
5. **Tag** `customer-app-v1.2.3-prod`.
6. **EAS Build** production.
7. **Submit App Store / Play Store**.

### 3.4 OTA update workflow

Trigger: tag `customer-app-v1.2.3-ota`.

Job:
1. **EAS Update** publish JS bundle.
2. **Rollout 10%** → monitor → 100%.

> Lưu ý: OTA chỉ áp dụng cho JS code, **không** thay đổi business logic FinTech (xem `03-mobile-skeleton.md` §7.2).

---

## 4. Web pipeline — `superapp-web`

### 4.1 Workflow

```
.github/workflows/
├─ pr.yml                         (lint, type, test, lighthouse)
├─ deploy-admin.yml
├─ deploy-merchant.yml
└─ deploy-landing.yml
```

### 4.2 `pr.yml` outline

Job:
1. Setup Node 20 + pnpm.
2. Turbo lint + type-check + test.
3. **Build** Next.js production.
4. **Lighthouse CI** — score LCP, FID, CLS.
5. **Playwright E2E** smoke test.
6. **Bundle size** check.
7. **Preview deploy** Vercel (per PR).
8. PR comment với link preview + Lighthouse score.

### 4.3 `deploy-admin.yml`

Trigger: merge main.

Job:
1. Build Docker image (standalone Next.js).
2. Push ECR.
3. Update `superapp-infra` values.
4. ArgoCD sync staging → prod (manual approve).
5. Canary 10% → 100%.

### 4.4 `deploy-landing.yml`

Trigger: merge main.

Job:
1. Build Next.js (SSG).
2. Deploy Cloudflare Pages hoặc Vercel.
3. Invalidate CDN cache.
4. Notify Slack.

---

## 5. Infra pipeline — `superapp-infra`

### 5.1 Workflow

```
.github/workflows/
├─ terraform-plan.yml             (PR — plan + comment)
├─ terraform-apply.yml            (merge main — apply staging auto, prod manual)
├─ helm-lint.yml                  (lint Helm chart)
├─ helm-diff.yml                  (PR — diff staging vs main)
├─ drift-detection.yml            (cron daily)
└─ argocd-app-sync.yml            (notify ArgoCD)
```

### 5.2 `terraform-plan.yml`

Trigger: PR opened.

Job:
1. **Setup Terraform** + AWS auth via OIDC.
2. **tf fmt + validate**.
3. **tf plan** cho staging.
4. **Comment plan** vào PR (truncate dài).
5. **Cost estimate** via Infracost.
6. **Security** tfsec.

### 5.3 `terraform-apply.yml`

Trigger: merge main.

Job:
1. **Apply staging** auto.
2. **Wait 1 ngày** stability check.
3. **Apply prod** với manual approve (GitHub Environments protection).

### 5.4 `helm-lint.yml`

Trigger: PR đổi `helm-charts/`.

Job:
1. `helm lint` mọi chart.
2. `helm template` render check.
3. `kubectl --dry-run` validate manifest.
4. `kubescape` policy check.

### 5.5 `drift-detection.yml`

Cron daily:
- tf plan cả staging + prod.
- Nếu diff không phải 0 → alert (manual change console).

---

## 6. Quality Gates

Mọi PR muốn merge phải pass:

| Gate | Backend | Mobile | Web | Infra |
|---|---|---|---|---|
| Lint | ✅ | ✅ | ✅ | ✅ |
| Type check | — | ✅ | ✅ | ✅ |
| Unit test | ✅ | ✅ | ✅ | — |
| Integration test | ✅ | (Detox) | (Playwright) | — |
| Coverage threshold | ✅ | ✅ | ✅ | — |
| SAST (CodeQL) | ✅ | ✅ | ✅ | tfsec |
| Dependency scan (Snyk) | ✅ | ✅ | ✅ | ✅ |
| Container scan (Trivy) | ✅ | — | ✅ | — |
| License check | ✅ | ✅ | ✅ | — |
| 1 approval | P2/P3 | All | All | All |
| 2 approval | P0/P1 | — | Admin app | Prod env |

---

## 7. Branching & Merge

### 7.1 Trunk-based

- `main` luôn deploy được.
- Feature branch ≤ 3 ngày.
- Squash merge (1 commit per PR).

### 7.2 Merge queue

GitHub Merge Queue ENABLED:
- Tự rebase branch lên latest main trước merge.
- Test lại với latest main → pass mới merge.
- Tránh "broken main" do 2 PR merge cùng lúc conflict logic.

### 7.3 Branch protection

| Rule | main | release/* |
|---|---|---|
| Require PR | ✅ | ✅ |
| Require status checks | ✅ all | ✅ all |
| Require approvals | 1 (P2/P3), 2 (P0/P1) | 2 |
| Dismiss stale review | ✅ | ✅ |
| Linear history | ✅ | ✅ |
| Signed commits | ✅ | ✅ |
| Force push | ❌ | ❌ |
| Delete | ❌ | ❌ |

---

## 8. Environments

| Env | Trigger | Auto / Manual |
|---|---|---|
| `local` | `make up` | Manual |
| `dev` | Push PR | Auto (preview) |
| `staging` | Merge main | Auto |
| `prod-canary` (10%) | Tag release | Manual approve |
| `prod-50` | 30 phút post-canary OK | Auto bot |
| `prod-100` | 30 phút post-50 OK | Auto bot |

GitHub Environments:
- `staging` — auto-deploy
- `prod` — required reviewer: 2 (CTO + ops)

---

## 9. Secrets in CI

### 9.1 GitHub Secrets

| Secret | Scope | Mục đích |
|---|---|---|
| `AWS_ROLE_ARN` | Repository | OIDC assume IAM role |
| `SNYK_TOKEN` | Org | Vulnerability scan |
| `SONAR_TOKEN` | Org | Code quality |
| `SLACK_WEBHOOK` | Repository | Notification |
| `EAS_TOKEN` | Mobile repo | Expo Application Services |
| `EXPO_APPLE_APP_SPECIFIC_PASSWORD` | Mobile repo | App Store upload |

### 9.2 OIDC AWS

KHÔNG dùng long-lived access key. Setup GitHub OIDC provider:
```
roleArn: arn:aws:iam::<acct>:role/github-actions-superapp
audience: sts.amazonaws.com
```

### 9.3 Secret rotation

Cron monthly:
- Rotate Snyk token, Sonar token.
- Verify pipeline pass với secret mới.

---

## 10. Notifications

### 10.1 Slack channels

| Channel | Mục đích |
|---|---|
| `#deployments` | Mọi deploy success/fail |
| `#alerts-p0` | Pipeline P0 fail |
| `#dev-backend` | PR + build status backend |
| `#dev-mobile` | Mobile build status |
| `#sre` | Infra change |
| `#security` | SAST/Snyk critical |

### 10.2 Template

```
✅ wallet-service deployed staging
- Commit: abc123 (feat(wallet): add P2P limit)
- Author: @user
- Image: superapp/wallet-service:1.2.3-abc123
- Coverage: 82% (+1.2%)
- Dashboard: <link>
```

---

## 11. Caching strategy

| Layer | Cache |
|---|---|
| Gradle | `~/.gradle/caches`, `~/.gradle/wrapper` |
| pnpm | `~/.local/share/pnpm/store` |
| Turbo | Vercel Remote Cache hoặc S3 |
| Docker layer | BuildKit cache + ECR |
| Maven artifact | Nexus proxy mirror |
| npm | Verdaccio proxy mirror |

Target: cold build < 15 phút, warm build < 5 phút.

---

## 12. Monitoring CI itself

- **Action Insights** GitHub native.
- **Datadog CI Visibility** (paid) — flaky test detection, perf trend.
- Metric:
  - PR build time p95
  - Flaky test rate
  - Cost per build
- Alert: build time tăng > 20% → investigate.

---

## 13. Anti-patterns CI/CD

- 🚧 **Skip --no-verify** hook để PR pass nhanh → bypass quality gate.
- 🚧 **kubectl apply manual prod** → state ngoài git, không trace được.
- 🚧 **Push image latest tag** → không reproduce được rollback.
- 🚧 **Build mọi service mỗi PR** dù chỉ đổi 1 → 1h build, dev nản. Bắt buộc detect changed.
- 🚧 **Test trên H2** rồi prod Postgres → fail dialect khác.
- 🚧 **Secret commit git** thậm chí "private repo" → lộ.
- 🚧 **Long-lived AWS access key** trong Secrets → key leak. Phải OIDC.
- 🚧 **Không canary** P0 service → bug lan toàn user.
- 🚧 **Approve PR mình tự mở** → check 4 eye principle.
- 🚧 **Merge queue disabled** → broken main do conflict.
- 🚧 **CI chỉ test happy path** → bug edge case lên prod.

---

## 14. Checkpoint

1. Vẽ flow "PR commit → prod" bằng giấy. Có bao nhiêu gate?
2. Vì sao dùng OIDC AWS thay vì access key trong GitHub Secrets?
3. Canary 10% — gate gì để chuyển 50%?
4. Quality gate cho `wallet-service` khác `notification-service` ở điểm nào?
5. Merge queue giải quyết vấn đề gì?

---

➡️ **Tiếp theo:** [`README.md`](./README.md) — mục lục skeleton.
