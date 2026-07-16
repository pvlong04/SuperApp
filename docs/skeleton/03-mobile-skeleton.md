# 03 — Mobile Skeleton (`superapp-mobile`)

> Cấu trúc 3 app React Native + shared packages. Tổ chức theo **feature-based folder** để dễ tách team theo domain.

---

## 1. Cây thư mục root

```
superapp-mobile/
├─ README.md
├─ package.json                   (workspaces config)
├─ pnpm-workspace.yaml
├─ turbo.json                     (Turborepo task pipeline)
├─ tsconfig.base.json
├─ .eslintrc.cjs
├─ .prettierrc
├─ .gitignore
│
├─ apps/                          ⭐ 3 mobile app
│  ├─ customer-app/               (Shopee + Grab + Wallet view)
│  ├─ driver-app/                 (Tài xế)
│  └─ merchant-app/               (Seller + Restaurant)
│
├─ packages/                      ⭐ shared lib
│  ├─ ui/                         (component lib)
│  ├─ api-client/                 (gen từ OpenAPI)
│  ├─ auth/                       (OIDC + PKCE + biometric)
│  ├─ design-tokens/              (colors, spacing, typo)
│  ├─ i18n/                       (i18next wrapper)
│  ├─ telemetry/                  (Sentry + OTel-web)
│  ├─ utils/                      (formatCurrency, parsePhone,...)
│  └─ tsconfig/                   (base tsconfig presets)
│
├─ scripts/
│  ├─ gen-api.sh                  (gen api-client từ OpenAPI bundle)
│  ├─ release-customer.sh         (EAS build)
│  └─ icon-fonts.sh
│
├─ .github/workflows/
│  ├─ pr.yml                      (lint, type, test)
│  ├─ release-customer.yml
│  ├─ release-driver.yml
│  └─ release-merchant.yml
│
└─ docs/
   └─ ARCHITECTURE.md
```

---

## 2. Folder 1 app mẫu (`apps/customer-app/`)

```
apps/customer-app/
├─ README.md
├─ package.json                   (deps + workspace links)
├─ app.json                       (Expo / RN config)
├─ babel.config.js
├─ metro.config.js                (RN bundler)
├─ tsconfig.json
├─ eas.json                       (Expo Application Services build profile)
│
├─ android/                       (native project)
├─ ios/                           (native project)
│
├─ src/
│  ├─ app/                        ⭐ entry + navigation
│  │  ├─ App.tsx
│  │  ├─ providers/               (QueryClient, Theme, Auth, i18n)
│  │  ├─ navigation/
│  │  │  ├─ RootNavigator.tsx
│  │  │  ├─ AuthStack.tsx
│  │  │  ├─ TabNavigator.tsx
│  │  │  └─ types.ts              (typed routes)
│  │  └─ deeplinks/
│  │
│  ├─ features/                   ⭐ feature folders
│  │  ├─ auth/
│  │  │  ├─ screens/
│  │  │  │  ├─ LoginScreen.tsx
│  │  │  │  ├─ OtpVerifyScreen.tsx
│  │  │  │  └─ KycSubmitScreen.tsx
│  │  │  ├─ hooks/
│  │  │  ├─ api/
│  │  │  └─ types.ts
│  │  ├─ marketplace/
│  │  │  ├─ screens/
│  │  │  │  ├─ HomeFeedScreen.tsx
│  │  │  │  ├─ ProductDetailScreen.tsx
│  │  │  │  ├─ CartScreen.tsx
│  │  │  │  ├─ CheckoutScreen.tsx
│  │  │  │  ├─ OrderListScreen.tsx
│  │  │  │  └─ OrderDetailScreen.tsx
│  │  │  ├─ components/
│  │  │  ├─ hooks/
│  │  │  └─ api/
│  │  ├─ delivery/
│  │  │  ├─ food/
│  │  │  ├─ ride/
│  │  │  └─ parcel/
│  │  ├─ wallet/
│  │  │  ├─ screens/
│  │  │  │  ├─ WalletHomeScreen.tsx
│  │  │  │  ├─ TopupScreen.tsx
│  │  │  │  ├─ TransferScreen.tsx
│  │  │  │  ├─ QrPayScreen.tsx
│  │  │  │  └─ TransactionHistoryScreen.tsx
│  │  │  └─ ...
│  │  ├─ loyalty/
│  │  │  └─ screens/
│  │  │     ├─ PointsScreen.tsx
│  │  │     ├─ TierScreen.tsx
│  │  │     └─ RewardCenterScreen.tsx
│  │  ├─ voucher/
│  │  ├─ notification/
│  │  ├─ support/
│  │  └─ profile/
│  │
│  ├─ shared/                     (in-app shared, không up tới `packages/`)
│  │  ├─ components/
│  │  ├─ hooks/
│  │  └─ constants/
│  │
│  ├─ state/                      ⭐ global state
│  │  ├─ authStore.ts             (Zustand)
│  │  ├─ cartStore.ts
│  │  ├─ themeStore.ts
│  │  └─ notificationStore.ts
│  │
│  ├─ services/                   (wrapper api-client + business helper)
│  │  └─ analytics.ts
│  │
│  ├─ types/                      (global types)
│  │
│  └─ assets/
│     ├─ images/
│     ├─ fonts/
│     └─ icons/
│
└─ __tests__/
   ├─ unit/
   └─ e2e/                        (Detox)
```

**Số screen ước tính (customer-app):** ~80 screen × 5 feature chính → tổ chức theo feature folder để KHÔNG sa lầy 1 thư mục flat 80 file.

---

## 3. Folder `driver-app/`

Cấu trúc tương tự `customer-app` nhưng feature khác:

```
apps/driver-app/src/features/
├─ auth/
├─ onboarding/                    (KYC chuyên biệt + GPLX + bảo hiểm)
├─ shifts/                        (ONLINE/OFFLINE/BREAK)
├─ trips/                         (food, ride, parcel — góc nhìn driver)
│  ├─ offer/                      (push offer screen + accept/reject)
│  ├─ pickup/
│  ├─ in-transit/
│  └─ complete/
├─ earnings/                      (thu nhập, withdraw)
├─ rating/
├─ navigation-overlay/            (Google Maps / Mapbox SDK)
└─ profile/
```

**Đặc thù driver-app:**
- WebSocket connection liên tục với `tracking-service` để nhận offer.
- Background location update (5s) — cần permission `ALWAYS`.
- Tốn battery → optimize: chỉ stream khi ONLINE; pause khi BREAK.

---

## 4. Folder `merchant-app/`

```
apps/merchant-app/src/features/
├─ auth/
├─ kyb/                           (Seller KYB onboarding)
├─ products/                      (Seller)
│  ├─ list/
│  ├─ create/
│  ├─ edit-variants/
│  └─ inventory/
├─ orders/                        (Seller — đơn nhận)
│  ├─ pending/
│  ├─ confirmed/
│  └─ history/
├─ restaurant/                    (chỉ hiện nếu là Restaurant)
│  ├─ menu/
│  ├─ availability/               (toggle ON/OFF, out-of-stock món)
│  └─ orders/                     (60s accept window)
├─ payouts/
├─ marketing/                     (voucher, flash sale)
└─ profile/
```

**Đặc thù merchant-app:**
- 1 user có thể vừa là Seller (Marketplace) vừa là Restaurant (Delivery) — UI toggle giữa 2 mode.
- Notification accept order 60s — cần push + alert âm thanh.

---

## 5. Convention

### 5.1 Folder organization — Feature-based

```
feature-name/
├─ screens/
├─ components/                    (private cho feature)
├─ hooks/                         (useXxx)
├─ api/                           (wrapper api-client cho feature)
├─ store/                         (slice Zustand riêng nếu cần)
├─ types.ts
└─ index.ts                       (public API của feature — chỉ export cái cần)
```

**Lý do:** dev mới làm "wallet" chỉ cần đụng `features/wallet/`. Không phải nhảy 5 folder type-based (screens/, hooks/, services/,...).

### 5.2 Navigation

- **React Navigation 6:**
  - `RootNavigator` — switch `AuthStack` ↔ `MainStack`
  - `MainStack` chứa `TabNavigator` (5 tab: Home / Marketplace / Delivery / Wallet / Profile)
  - Mỗi tab có Stack riêng
- **Typed routes:**
  ```
  navigation.navigate('OrderDetail', { orderId: '...' })
  ```
  Type-safe — sai param compile fail.
- **Deep link:** `superapp://order/{orderId}`, `superapp://wallet/qr/{qrCode}` (mở app từ push hoặc QR scan).

### 5.3 State management

| State | Tool | Lý do |
|---|---|---|
| Server state (API data) | TanStack Query | Cache, refetch, optimistic update |
| Auth (token, user) | Zustand + SecureStore | Persist + reactive |
| Cart | Zustand + AsyncStorage | Persist offline |
| Theme | Zustand | Light/dark toggle |
| UI state (modal, toast) | useState + Context | Local |

> Tránh Redux trừ khi có lý do — Zustand đơn giản hơn cho RN.

### 5.4 Forms

- **React Hook Form** + **Zod** (validation schema).
- Schema có thể share giữa form mobile + backend validate (cùng JSON Schema).

### 5.5 API

- `packages/api-client` auto-gen từ OpenAPI bundle.
- Wrap thành TanStack Query hooks:
  ```
  useTransferMoney() → { mutate, isPending, error }
  useWalletBalance() → { data, isLoading }
  ```
- Bearer token tự inject từ `packages/auth`.

### 5.6 Internationalization (i18n)

- `packages/i18n` wrap i18next.
- Namespace per feature: `marketplace.json`, `wallet.json`,...
- Load lazy theo feature mở.
- Format: ICU MessageFormat (số nhiều, ngày).

```
// Trong code:
t('wallet.transfer.success', { amount: formatCurrency(100000) })
// → "Đã chuyển 100.000 ₫ thành công"
```

---

## 6. Auth flow

```mermaid
sequenceDiagram
    participant APP as App
    participant SS as SecureStore
    participant IDP as iam-service
    participant BIO as Biometric

    APP->>SS: read access_token
    alt Token còn hiệu lực
        APP->>APP: render Home
    else Token hết hạn
        APP->>SS: read refresh_token
        alt RT còn
            APP->>IDP: POST /auth/refresh
            IDP-->>APP: new access + refresh
            APP->>SS: write
        else RT hết hoặc không có
            APP->>APP: show LoginScreen
            APP->>IDP: POST /auth/otp/request (phone)
            IDP-->>APP: otp_session_id
            APP->>APP: show OtpScreen
            APP->>IDP: POST /auth/otp/verify
            IDP-->>APP: tokens
            APP->>SS: write
        end
    end
    APP->>BIO: enroll biometric (optional)
```

**Trước mỗi transaction lớn (P2P > 20tr):**
1. Yêu cầu PIN ví hoặc biometric.
2. Server thấy `Step-Up-Auth: BIOMETRIC|PIN` header → cho phép.

---

## 7. Build & Release

### 7.1 EAS Build (Expo)

`eas.json` mỗi app:
- Profile `development` (dev client, Internal Testing)
- Profile `preview` (TestFlight, Internal Testing)
- Profile `production` (App Store + Play Store)

CI workflow:
1. PR → preview build (gửi link cho QA).
2. Merge main → preview build + auto upload internal.
3. Tag `customer-app-v1.2.3` → production build → store submit.

### 7.2 OTA Update

- Expo Updates hoặc CodePush.
- Chỉ JS bundle (không thay đổi native code).
- Useful cho hotfix nhỏ không cần store review.
- **Tránh** thay đổi business logic FinTech qua OTA — phải qua audit.

### 7.3 Native dependency

Tránh native lib lung tung. Mỗi lần thêm:
- ADR ghi lại lý do.
- Test cả iOS + Android trước merge.

---

## 8. Testing

| Loại | Tool | Coverage target |
|---|---|---|
| Unit | Jest | Utils, hooks pure |
| Component | React Native Testing Library | Component có logic |
| Integration | Mock Service Worker (MSW) + RTL | Feature flow |
| E2E | Detox | Smoke test critical flow (login, đặt hàng, P2P) |
| Visual | Storybook + Chromatic | `packages/ui` components |

---

## 9. Performance

| Khía cạnh | Hành động |
|---|---|
| Cold start | < 2s trên mid-range Android |
| Bundle size | Code splitting per app, KHÔNG import toàn bộ lib |
| Image | Lazy load + cache (`expo-image`) |
| List | `FlashList` (Shopify) cho list dài (orders, products) |
| Animation | `react-native-reanimated` v3 — chạy worklet trên UI thread |
| Memory | Profile mỗi tuần, leak detection |

---

## 10. Permission

| App | Permission cần | Khi xin |
|---|---|---|
| Customer | Notification (default), Camera (QR scan, photo review), Location (delivery address), Photos (review upload) | Khi user vào feature |
| Driver | Notification, Location ALWAYS (background), Camera (CCCD), Phone (call ẩn danh) | Onboarding |
| Merchant | Notification (cao priority cho 60s order accept), Camera (QR scan, product photo) | Onboarding |

**Best practice:** xin permission **just-in-time** (khi cần dùng), kèm giải thích vì sao.

---

## 11. Offline support

| Use case | Cách xử lý |
|---|---|
| Driver đang giao mất mạng | Cache trip → đệm location → sync khi có lại |
| Customer add to cart | Lưu local Zustand → sync khi có mạng |
| Wallet payment | KHÔNG offline — bắt buộc online (compliance) |
| Browse catalog | Cache list + image — đọc được offline (read-only) |

`@react-native-community/netinfo` để detect connection.

---

## 12. Anti-patterns Mobile

- 🚧 **Folder type-based** (screens/, hooks/, services/ flat) → 80 screen 1 thư mục, dev mới đứng hình.
- 🚧 **Redux cho mọi state** → boilerplate dày. Zustand đủ Phase 1.
- 🚧 **Lưu token trong AsyncStorage** → leak. Phải SecureStore (Keychain/Keystore).
- 🚧 **Inline style mọi nơi** → khó maintain design system. Dùng `design-tokens`.
- 🚧 **Hardcode string trong code** → không i18n được.
- 🚧 **Native dep thêm bừa bãi** → bundle size phình, conflict version.
- 🚧 **Background location ALWAYS cho Customer app** → battery drain + lo ngại privacy.
- 🚧 **Không test E2E** → release crash mới biết.
- 🚧 **OTA update logic FinTech** → vi phạm review process compliance.
- 🚧 **Stream WebSocket Customer app khi không cần** → tốn pin. Chỉ open WS khi xem tracking screen.

---

## 13. Checkpoint

1. SuperApp có bao nhiêu mobile app? Mỗi app phục vụ ai?
2. Vì sao folder theo feature thay vì theo type?
3. State management: TanStack Query lo gì, Zustand lo gì?
4. Driver app background location dùng gì? Tránh issue battery ra sao?
5. OTA update không được dùng cho gì?

---

➡️ **Tiếp theo:** [`04-web-skeleton.md`](./04-web-skeleton.md) — cấu trúc Next.js.
