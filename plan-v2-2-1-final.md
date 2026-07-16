# SuperApp - Gradle Project Structure

## 📁 Complete Project Structure

```
SuperApp/
│
├── Root Configuration Files
├── build.gradle                    # Root Gradle build file
├── settings.gradle                 # Gradle settings (module declarations)
├── .env.example                    # Environment variables template
├── .gitignore                      # Git ignore rules
├── README.md                       # Project overview
├── DEVELOPMENT.md                  # Development setup guide
├── STRUCTURE.md                    # This structure reference
│
├── Docker Compose Files
├── docker-compose.yml              # Production setup
├── docker-compose.dev.yml          # Development setup
│
├── superapp-backend/               # Spring Boot Backend (Gradle Multi-Module)
│   ├── build.gradle                # Backend aggregator
│   ├── Dockerfile                  # Dev Docker image
│   ├── Dockerfile.prod             # Production Docker image
│   │
│   ├── common/                     # Shared module
│   │   └── build.gradle
│   │
│   ├── module-identity/            # Identity Management Module
│   │   └── build.gradle
│   │
│   ├── module-session/             # Session Management Module
│   │   └── build.gradle
│   │
│   ├── module-user/                # User Management Module
│   │   └── build.gradle
│   │
│   ├── module-catalog/             # Product Catalog Module
│   │   └── build.gradle
│   │
│   ├── module-cart/                # Shopping Cart Module
│   │   └── build.gradle
│   │
│   ├── module-order/               # Order Management Module
│   │   └── build.gradle
│   │
│   ├── module-returns/             # Returns & Refunds Module
│   │   └── build.gradle
│   │
│   ├── module-merchant/            # Merchant Management Module
│   │   └── build.gradle
│   │
│   ├── module-driver/              # Driver Management Module
│   │   └── build.gradle
│   │
│   ├── module-ride/                # Ride Sharing Module
│   │   └── build.gradle
│   │
│   ├── module-food/                # Food Delivery Module
│   │   └── build.gradle
│   │
│   ├── module-payment/             # Payment Processing Module
│   │   └── build.gradle
│   │
│   ├── module-wallet/              # Digital Wallet Module
│   │   └── build.gradle
│   │
│   ├── module-promotion/           # Promotions & Coupons Module
│   │   └── build.gradle
│   │
│   ├── module-review/              # Reviews & Ratings Module
│   │   └── build.gradle
│   │
│   ├── module-chat/                # Chat/Messaging Module
│   │   └── build.gradle
│   │
│   ├── module-notification/        # Notifications Module
│   │   └── build.gradle
│   │
│   ├── module-search/              # Search Engine Module
│   │   └── build.gradle
│   │
│   ├── module-ai/                  # AI Integration Module
│   │   └── build.gradle
│   │
│   ├── module-admin/               # Admin Dashboard Module
│   │   └── build.gradle
│   │
│   └── src/main/
│       ├── java/com/superapp/
│       │   └── SuperAppApplication.java   # Main Spring Boot class
│       │
│       └── resources/
│           ├── application.yml            # Default config
│           ├── application-dev.yml        # Dev profile
│           ├── application-prod.yml       # Prod profile
│           ├── messages_vi.properties     # Vietnamese i18n
│           ├── messages_en.properties     # English i18n
│           └── db/migration/
│               └── (Flyway migrations)
│
├── superapp-web/                   # React Frontend (Vite + TypeScript)
│   ├── package.json                # NPM dependencies
│   ├── vite.config.ts              # Vite configuration
│   ├── tsconfig.json               # TypeScript configuration
│   ├── Dockerfile.dev              # Dev Docker image
│   ├── Dockerfile.prod             # Production Docker image
│   │
│   └── src/
│       ├── api/
│       │   ├── axiosClient.ts
│       │   ├── sseClient.ts
│       │   └── wsClient.ts
│       │
│       ├── features/               # Feature modules
│       │   ├── auth/
│       │   ├── marketplace/
│       │   ├── delivery/
│       │   └── ...
│       │
│       ├── pages/
│       │   ├── Dashboard.tsx
│       │   ├── Login.tsx
│       │   └── ...
│       │
│       ├── components/
│       │   ├── Layout/
│       │   ├── Navigation/
│       │   └── ...
│       │
│       ├── hooks/
│       │   ├── useAuth.ts
│       │   ├── useApi.ts
│       │   └── ...
│       │
│       ├── store/
│       │   └── (Zustand stores)
│       │
│       ├── types/
│       │   └── index.ts
│       │
│       ├── i18n/
│       │   ├── vi.json
│       │   └── en.json
│       │
│       └── App.tsx
│
├── superapp-ai/                    # Python FastAPI Backend
│   ├── pyproject.toml              # Python dependencies (Poetry)
│   ├── Dockerfile                  # Dev Docker image
│   ├── Dockerfile.prod             # Production Docker image
│   │
│   └── app/
│       ├── main.py                 # FastAPI application
│       ├── chatbot/                # Chatbot service
│       ├── recommend/              # Recommendation engine
│       ├── fraud/                  # Fraud detection
│       ├── image_search/           # Image search service
│       └── shared/                 # Shared utilities
│
├── infrastructure/                 # Infrastructure & DevOps
│   │
│   ├── mysql/
│   │   └── init.sql                # Database initialization
│   │
│   ├── qdrant/
│   │   ├── collections-init.sh
│   │   └── qdrant.conf
│   │
│   ├── nginx/
│   │   ├── nginx.dev.conf          # Development config
│   │   ├── nginx.prod.conf         # Production config
│   │   ├── nginx.web.conf          # React config
│   │   └── certs/                  # SSL certificates
│   │       ├── cert.pem
│   │       └── key.pem
│   │
│   └── monitoring/
│       ├── prometheus.yml          # Prometheus config
│       ├── grafana/
│       │   └── provisioning/
│       │       ├── dashboards/
│       │       └── datasources/
│       └── alerting/
│           └── alerts.yml
│
├── docs/                           # Documentation (existing)
│   ├── 00-overview.md
│   ├── 01-business-requirements.md
│   ├── 02-use-cases/
│   ├── 04-domain-design/
│   ├── 06-api-design/
│   └── ...
│
└── .github/
    └── workflows/
        └── ci-cd.yml               # GitHub Actions CI/CD
```

## 🔧 Build Tool Hierarchy

```
Root (build.gradle, settings.gradle)
│
├─ superapp-backend (build.gradle)
│  ├─ common (build.gradle)
│  └─ 20 modules (build.gradle each)
│
├─ superapp-web (package.json)
│
└─ superapp-ai (pyproject.toml)
```

## 📦 Services in Docker Compose

### Development (`docker-compose.dev.yml`)

-   MySQL 8.0
-   Redis 7.0
-   MinIO (S3)
-   Qdrant (Vector DB)
-   Spring Boot Backend
-   Python AI Service
-   React Frontend
-   Nginx (Port 80)
-   Prometheus
-   Grafana

### Production (`docker-compose.yml`)

-   All dev services
-   Plus optimizations (non-root users, logging, health checks)

## 🚀 How to Build

### Entire Project

```bash
./gradlew build
```

### Specific Module

```bash
./gradlew :superapp-backend:module-identity:build
```

### Backend Only

```bash
./gradlew :superapp-backend:build
```

## 📋 Configuration Files

### Backend (YAML)

-   `application.yml` - Default configuration
-   `application-dev.yml` - Development overrides
-   `application-prod.yml` - Production overrides

### Frontend (Vite)

-   `vite.config.ts` - Build & preview configuration
-   `.env.local` - Frontend environment variables

### AI (Python)

-   `pyproject.toml` - Dependencies via Poetry
-   `.env` - Environment variables

## 🔐 Environment Files

-   `.env.example` - Template
-   `.env` - Copy this from example for local dev
-   Environment-specific in Docker Compose files

## 📊 Monitoring & Logging

### Metrics

-   Prometheus on port 9090
-   Metrics endpoint: `/actuator/prometheus`

### Visualization

-   Grafana on port 3000
-   Default: admin/admin

### Logs

-   Backend: `logs/superapp.log`
-   Docker: `docker-compose logs -f <service>`

## 🔄 CI/CD Pipeline

Located at `.github/workflows/ci-cd.yml`:

1.  Backend tests (Gradle + JUnit)
2.  Frontend tests (Jest/Vitest)
3.  AI tests (Pytest)
4.  Security scan (Trivy)
5.  Docker image build & push
6.  Staging deployment

## 📚 Key Files Summary

File

Purpose

`build.gradle`

Root project configuration

`settings.gradle`

Module declarations

`docker-compose.yml`

Production services

`docker-compose.dev.yml`

Development services

`application*.yml`

Backend configuration

`vite.config.ts`

Frontend build config

`pyproject.toml`

Python dependencies

`nginx.*.conf`

Reverse proxy config

`prometheus.yml`

Metrics collection

---

**Last Updated:** May 2026 **Status:** Ready for Development ✅