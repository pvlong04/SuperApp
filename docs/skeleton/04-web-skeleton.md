# 04 — Web Skeleton (`superapp-web`)

> 3 Next.js app + shared packages: **Admin Console** (nội bộ), **Merchant Portal** (seller + restaurant), **Landing** (marketing + SEO).

---

## 1. Cây thư mục root

```
superapp-web/
├─ README.md
├─ package.json                   (workspaces)
├─ pnpm-workspace.yaml
├─ turbo.json
├─ tsconfig.base.json
├─ .eslintrc.cjs
├─ .prettierrc
├─ tailwind.config.shared.ts      (base, mỗi app extend)
├─ .gitignore
│
├─ apps/                          ⭐ 3 Next.js app
│  ├─ admin/                      (admin.superapp.vn — internal)
│  ├─ merchant-portal/            (merchant.superapp.vn)
│  └─ landing/                    (www.superapp.vn — marketing)
│
├─ packages/
│  ├─ ui/                         (shadcn/ui based + Tailwind)
│  ├─ api-client/                 (gen từ OpenAPI — share với mobile workspace)
│  ├─ auth/                       (NextAuth.js OIDC config + helper)
│  ├─ design-tokens/              (color, spacing, typo — sync mobile)
│  ├─ charts/                     (Recharts wrapper)
│  ├─ i18n/                       (next-intl wrapper)
│  ├─ telemetry/                  (Sentry + RUM)
│  ├─ utils/
│  └─ tsconfig/                   (tsconfig presets)
│
├─ scripts/
│  ├─ gen-api.sh
│  └─ build-storybook.sh
│
├─ .github/workflows/
│  ├─ pr.yml
│  └─ deploy-{admin,merchant,landing}.yml
│
└─ docs/
```

---

## 2. Folder app `apps/merchant-portal/`

```
apps/merchant-portal/
├─ README.md
├─ package.json
├─ next.config.js                 (output: standalone, image domains, headers)
├─ tsconfig.json
├─ tailwind.config.ts             (extends shared)
├─ middleware.ts                  (auth check, locale, header inject)
├─ .env.example
│
├─ app/                           ⭐ Next.js 14 App Router
│  ├─ layout.tsx                  (root layout — provider, font)
│  ├─ globals.css
│  │
│  ├─ (auth)/                     (route group — không layout chung)
│  │  ├─ login/
│  │  │  └─ page.tsx
│  │  ├─ register/
│  │  └─ kyb/
│  │
│  ├─ (dashboard)/                (yêu cầu auth)
│  │  ├─ layout.tsx               (sidebar + header)
│  │  ├─ page.tsx                 (dashboard home)
│  │  ├─ products/
│  │  │  ├─ page.tsx              (list)
│  │  │  ├─ new/
│  │  │  ├─ [id]/
│  │  │  │  ├─ page.tsx           (detail/edit)
│  │  │  │  └─ variants/
│  │  │  └─ inventory/
│  │  ├─ orders/
│  │  │  ├─ page.tsx
│  │  │  └─ [id]/
│  │  ├─ payouts/
│  │  ├─ marketing/
│  │  │  ├─ vouchers/
│  │  │  └─ flash-sales/
│  │  ├─ analytics/
│  │  └─ settings/
│  │     ├─ profile/
│  │     ├─ kyb/
│  │     ├─ bank/
│  │     └─ users/                (sub-account của shop)
│  │
│  └─ api/                        ⭐ BFF route handlers
│     ├─ auth/
│     │  └─ [...nextauth]/route.ts
│     ├─ proxy/                   (proxy gọi backend, inject token server-side)
│     └─ webhook/                 (optional)
│
├─ components/                    (component dùng nội bộ app)
│  ├─ products/
│  ├─ orders/
│  └─ layout/
│     ├─ Sidebar.tsx
│     ├─ TopBar.tsx
│     └─ Breadcrumbs.tsx
│
├─ lib/                           (helper, hooks)
│  ├─ auth.ts
│  ├─ api.ts
│  └─ queries.ts                  (TanStack Query keys)
│
├─ public/                        (static)
│  ├─ images/
│  └─ favicon.ico
│
└─ __tests__/
   └─ e2e/                        (Playwright)
```

---

## 3. Folder app `apps/admin/`

```
apps/admin/app/
├─ layout.tsx
├─ (auth)/login/                  (MFA required)
├─ (admin)/
│  ├─ layout.tsx
│  ├─ users/                      (search user, suspend, freeze wallet)
│  ├─ kyc-review/                 (manual review)
│  ├─ disputes/                   (refund escalation)
│  ├─ fraud/                      (case list, rule management)
│  ├─ compliance/                 (AML alerts, audit log search)
│  ├─ marketplace/
│  │  ├─ products-review/
│  │  ├─ sellers-approve/
│  │  └─ categories/
│  ├─ delivery/
│  │  ├─ drivers-pending/
│  │  ├─ zones/                   (vẽ polygon trên map)
│  │  ├─ surge/
│  │  └─ dispatch-monitor/        (real-time dashboard)
│  ├─ settlement/                 (trigger payout batch, view history)
│  ├─ reconciliation/             (view discrepancy, resolve)
│  ├─ vouchers/                   (platform-funded campaigns)
│  ├─ support/                    (ticket queue, assign agent)
│  └─ audit-log/                  (search all admin actions)
└─ api/
```

**Đặc thù admin:**
- **Subdomain riêng** `admin.superapp.vn` — DNS + cert riêng.
- **IP allowlist** + mTLS (Cloudflare Access hoặc Tailscale).
- **Force MFA** (TOTP) cho mọi admin user.
- **Audit log immutable** cho mọi action — log file riêng + S3 WORM bucket.

---

## 4. Folder app `apps/landing/`

```
apps/landing/app/
├─ layout.tsx                     (SEO meta, OG)
├─ page.tsx                       (homepage)
├─ about/
├─ features/
│  ├─ marketplace/
│  ├─ delivery/
│  └─ wallet/
├─ blog/
│  ├─ page.tsx
│  └─ [slug]/
├─ partners/                      (cho merchant, driver tiềm năng)
│  ├─ become-seller/
│  ├─ become-driver/
│  └─ become-restaurant/
├─ legal/
│  ├─ terms/
│  ├─ privacy/                    (NĐ 13 compliance)
│  └─ cookies/
└─ contact/
```

**Đặc thù landing:**
- **SSG mặc định** (Static Site Generation) — build time render → CDN.
- **SEO** — meta, OG image dynamic per page.
- **i18n vi/en** — `app/[locale]/page.tsx`.
- **Analytics** GA4 + Meta Pixel.
- **Form lead capture** → gửi vào `cdp-service`.

---

## 5. Convention

### 5.1 Next.js 14 App Router + RSC

- **Server Components** mặc định — fetch data trên server, không expose token client.
- **Client Components** chỉ khi cần state/event (`'use client'`).
- **Route groups** `(name)` để share layout không thay path.
- **Dynamic routes** `[id]`, **catch-all** `[...slug]`.

### 5.2 Data fetching

| Loại | Tool |
|---|---|
| Server component fetch | Native `fetch()` với revalidate |
| Client component | TanStack Query |
| Mutation | TanStack Query `useMutation` |
| Real-time | WebSocket (`packages/ui/hooks/useWebSocket`) |

**BFF pattern:**
- Client gọi `/api/proxy/...` (Next.js API route).
- Route handler thêm token server-side, gọi `backend-api.superapp.vn`.
- Lý do: KHÔNG expose access token cho browser (XSS risk).

### 5.3 Styling

- **Tailwind CSS** utility-first.
- **shadcn/ui** — copy component vào `packages/ui` (không phải lib npm — own code).
- **Design tokens** từ `packages/design-tokens` (cùng nguồn với mobile).
- **Dark mode** support qua `next-themes`.

### 5.4 Forms

- **React Hook Form** + **Zod**.
- Schema share với backend khi validate phức tạp.

### 5.5 Auth

- **NextAuth.js** với OIDC provider trỏ `iam-service`.
- Session JWT lưu HttpOnly cookie (KHÔNG localStorage).
- Refresh token tự động qua middleware Next.js.
- **MFA enforcement** ở middleware — chưa MFA → redirect `/auth/mfa`.

### 5.6 i18n

- **next-intl** — server-side render đúng locale.
- File `messages/{locale}.json` per namespace.
- URL: `/vi/products/...` hoặc cookie-based.

### 5.7 Charts (Admin)

- **Recharts** wrap trong `packages/charts`:
  - `LineChart`, `BarChart`, `PieChart`, `Heatmap`
  - Apply design tokens
  - Responsive container

---

## 6. Middleware (`middleware.ts`)

Logic ở edge runtime, chạy trước mọi request:

```
- Auth check (JWT valid?)
- MFA check (đã verify?)
- Locale detect (Accept-Language → cookie)
- Trace ID inject (X-Trace-Id)
- IP allowlist (admin only)
- Rate limit (Vercel Edge Config or Upstash Redis)
```

---

## 7. Build & Deploy

### 7.1 Output mode

```js
// next.config.js
output: 'standalone'
```

Tạo `.next/standalone/` chứa server.js + minimal deps → đóng Docker image nhỏ.

### 7.2 Docker image

```
FROM node:20-alpine AS deps
... install ...

FROM node:20-alpine AS builder
... build ...

FROM gcr.io/distroless/nodejs20
COPY --from=builder /app/.next/standalone ./
CMD ["server.js"]
```

### 7.3 Deploy target

| App | Target | Lý do |
|---|---|---|
| Admin | K8s self-host (EKS) | Cần mTLS + IP allowlist + integrate Istio |
| Merchant Portal | K8s self-host | Cùng cluster với backend cho latency |
| Landing | Vercel hoặc Cloudflare Pages | SSG + CDN tốt nhất, không cần backend liền kề |

### 7.4 Preview deployment

- Mỗi PR → preview URL qua Vercel hoặc K8s preview namespace.
- QA test trước merge.

---

## 8. Testing

| Loại | Tool |
|---|---|
| Unit | Jest + RTL |
| Integration | RTL + MSW |
| E2E | Playwright (cross-browser) |
| Visual | Chromatic (Storybook upload) |
| Accessibility | axe-core trong Playwright |
| Load | k6 cho admin (đảm bảo handle 100 concurrent admin) |

WCAG 2.1 AA cho admin + merchant — semantic HTML, ARIA, keyboard nav, contrast.

---

## 9. Performance

| Metric | Target | Cách |
|---|---|---|
| LCP | < 2.5s | SSG, image opt (`next/image`) |
| FID/INP | < 200ms | Lazy load heavy component |
| CLS | < 0.1 | Reserve space cho image, font swap |
| Bundle size | < 200KB JS per route | Code split, dynamic import |

Lighthouse CI trong pipeline.

---

## 10. Security

| Vấn đề | Mitigation |
|---|---|
| XSS | Sanitize user input (DOMPurify) + CSP header |
| CSRF | SameSite cookie + CSRF token cho mutation |
| Clickjacking | `X-Frame-Options: DENY` header |
| Open redirect | Whitelist redirect URL |
| Session fixation | Rotate session ID sau login |
| Admin compromise | MFA + IP allowlist + session timeout 30 phút |

CSP header trong `next.config.js`:
- `default-src 'self'`
- `script-src 'self' 'sha256-...'`
- `connect-src 'self' api.superapp.vn`
- Report-uri Sentry CSP endpoint.

---

## 11. Anti-patterns Web

- 🚧 **Lưu access token trong localStorage** → XSS lấy được. Phải HttpOnly cookie.
- 🚧 **Server Component gọi `useState`** → compile error. Hiểu rõ RSC vs Client Component.
- 🚧 **Dùng `fetch` trực tiếp tới backend từ client** → expose token. Phải qua BFF `/api/proxy`.
- 🚧 **Hardcode locale text** → không i18n được. next-intl từ đầu.
- 🚧 **Image không qua `next/image`** → CLS + bundle to.
- 🚧 **Bỏ qua middleware auth check** → admin route lộ. Middleware là first line of defense.
- 🚧 **Admin Console deploy chung subdomain** với customer app → CSP/cookie shared, leak nhau.
- 🚧 **Form submit không validate Zod server-side** → trust client = bị bypass.
- 🚧 **Polling 5s** cho real-time → tốn tài nguyên. WebSocket hoặc SSE.

---

## 12. Checkpoint

1. 3 Next.js app SuperApp có gì? Subdomain mỗi cái?
2. BFF pattern giải quyết vấn đề gì?
3. Landing app deploy ở đâu mà không phải K8s? Vì sao?
4. Server Component vs Client Component — chọn cái nào khi cần `useState`?
5. Tại sao admin app dùng MFA mandatory + IP allowlist?

---

➡️ **Tiếp theo:** [`05-infrastructure.md`](./05-infrastructure.md) — Docker, K8s, Helm, Terraform.
