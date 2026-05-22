# AtomQuest-Metrix

**Enterprise-grade goal tracking, approval workflows, and quarterly performance management — rebuilt for the cloud.**

[![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot%203.4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/Frontend-React%2018-61DAFB?style=for-the-badge&logo=react&logoColor=black)](https://react.dev/)
[![Vite](https://img.shields.io/badge/Build-Vite-646CFF?style=for-the-badge&logo=vite&logoColor=white)](https://vitejs.dev/)
[![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Cache-Redis-DC382D?style=for-the-badge&logo=redis&logoColor=white)](https://redis.io/)
[![Render](https://img.shields.io/badge/Deploy-Render-46E3B7?style=for-the-badge&logo=render&logoColor=black)](https://render.com/)
[![Vercel](https://img.shields.io/badge/Deploy-Vercel-000000?style=for-the-badge&logo=vercel&logoColor=white)](https://vercel.com/)
[![Polygon](https://img.shields.io/badge/Chain-Polygon-8247E5?style=for-the-badge&logo=polygon&logoColor=white)](https://polygon.technology/)
[![Anthropic](https://img.shields.io/badge/AI-Anthropic-Claude-191919?style=for-the-badge&logo=anthropic&logoColor=white)](https://www.anthropic.com/)

> **AtomQuest-Metrix** is a full-stack performance portal where employees draft weighted goal sheets, managers approve quarterly check-ins, and admins govern cycles, escalations, and audit trails — with **AI coaching**, **blockchain anchoring**, and **real-time notifications** baked in.

---

## 📋 Table of Contents

- [Project Overview](#-project-overview)
- [Core Features](#-core-features-the-pillars)
- [Architecture](#-architecture)
- [Tech Stack](#-tech-stack)
- [Project Phases](#-project-phases-the-journey)
- [Getting Started](#-getting-started-local-development)
- [Environment Variables](#-environment-variables)
- [Demo Accounts](#-demo-accounts)
- [API & Health](#-api--health)
- [License](#-license)

---

## 🎯 Project Overview

**AtomQuest-Metrix** (AtomQuest 1.0) is an enterprise goal-setting and tracking portal built for **AtomBerg**. It replaces spreadsheet chaos with a single system of record for:

| Capability | Description |
|---|---|
| **Goal sheets** | Structured goals with thrust area, UoM, targets, and weightage |
| **Approval workflows** | Manager approve / return / inline edit with full audit history |
| **Quarterly check-ins** | Actuals vs. plan with server-side scoring formulas |
| **Governance** | Admin cycle management, escalations, CSV/XLSX exports, and audit logs |

The platform enforces business rules **server-side** — goal weightages must sum to **100%**, each goal must be **≥ 10%**, and sheets are capped at **8 goals** — so debates end before they start.

---

## 🏛️ Core Features (The Pillars)

### 🔐 Stateless JWT Authentication & RBAC

- **HS256 JWT** access + refresh tokens with role claims (`admin`, `manager`, `employee`)
- Spring Security filter chain with `@PreAuthorize` method guards
- Public routes for login, refresh, health, and system info; admin-only `/api/v1/admin/**`
- Seamless Bearer token injection on the React client via Axios interceptors

### ⚡ Real-Time WebSockets

- Raw WebSocket endpoint at `/ws?token=<jwt>` (React-native, no STOMP required)
- Instant push for goal submissions, approvals, check-ins, and notifications
- Redis pub/sub bridge for multi-instance fan-out on Render

### 🤖 AI Integration (Anthropic + Redis Cache)

- Natural-language goal parsing, SMART scoring, and team **risk analysis**
- `@Cacheable` Redis layer to minimize API spend and latency
- **`auto` / `mock` / `live`** integration modes — demo-safe out of the box

### ⛓️ Blockchain Anchoring (Polygon)

- SHA-256 goal fingerprints anchored on **Polygon Amoy** when goals are locked
- Mock ledger for offline demos; live mode via **web3j**
- Verification UI with Polygonscan deep links

### ⏰ Async Workers & Scheduled Jobs

- `@Scheduled` cron jobs replace Celery for **escalations** (daily) and **quarterly reminders**
- `@Async` notification executor for email (JavaMail) and Microsoft Teams webhooks
- All jobs gated by `atomquest.jobs.enabled` — disabled in the `dev` profile

---

## 🏗️ Architecture

Production topology: **Vercel** hosts the SPA; **Render** runs the containerized Spring Boot API; managed Postgres and Redis back persistence and caching.

```mermaid
flowchart TB
    User(["👤 User Browser"])

    subgraph Vercel["Vercel — React 18 / Vite / TypeScript"]
        SPA["Static SPA<br/>VITE_API_BASE_URL<br/>VITE_WS_URL"]
    end

    subgraph Render["Render — Spring Boot 3.x Docker Container"]
        API["REST API<br/>/api/v1/*"]
        WS["WebSocket<br/>/ws"]
        Jobs["@Scheduled Jobs<br/>@Async Notifications"]
    end

    subgraph Data["Render Managed Data"]
        PG[("PostgreSQL<br/>Flyway migrations")]
        Redis[("Redis<br/>Cache + Pub/Sub")]
    end

    subgraph External["External APIs"]
        Claude["Anthropic Claude<br/>Goal AI + Risk"]
        Polygon["Polygon Web3<br/>Audit anchoring"]
    end

    User -->|"HTTPS"| SPA
    SPA -->|"REST (HTTPS)"| API
    SPA -->|"WSS"| WS
    API --> PG
    API --> Redis
    WS --> Redis
    Jobs --> PG
    API --> Claude
    API --> Polygon
```

**Key engineering decisions:**

- **Multi-stage Dockerfile** — Maven dependency layer caching + Temurin 17 JRE runtime (~512 MiB tuned)
- **`RenderDatabaseEnvironmentPostProcessor`** — auto-converts `postgres://` URLs to JDBC
- **Dynamic CORS / WebSocket origins** via `atomquest.cors-origins` env vars
- **Frontend env injection** — `VITE_*` vars baked at Vercel build time

---

## 🛠️ Tech Stack

| Layer | Technologies |
|---|---|
| **Frontend** | React 18 · TypeScript · Vite 6 · TanStack Query · React Router 7 · Tailwind CSS · Radix UI · Recharts · Axios |
| **Backend** | Java 17 · Spring Boot 3.4 · Spring Security · Spring Data JPA · Spring WebSocket · Flyway · JJWT · web3j · Apache POI |
| **Database** | PostgreSQL 15 (prod) · H2 in-memory (dev profile) |
| **Cache & Messaging** | Redis 7 — AI response cache, WebSocket pub/sub bridge |
| **Infra / DevOps** | Docker multi-stage builds · Render (API + Postgres + Redis) · Vercel (frontend CDN) · Maven · GitHub |

---

## 🚀 Project Phases (The Journey)

| Phase | Focus | Highlights |
|---|---|---|
| **Phase 1** | **Backend migration** | Python/FastAPI + Celery → **Java 17 / Spring Boot 3**; preserved `/api/v1/*` contract so the React client required **zero breaking changes** |
| **Phase 2** | **Product pillars** | Wired Anthropic AI, Polygon blockchain, raw WebSockets, Redis caching, async notifications, and scheduled escalation/reminder jobs |
| **Phase 3** | **Cloud deployment** | Production Dockerfile, `application-prod.yml`, Render env processors, dynamic CORS, Vercel `VITE_*` config — live on **Render + Vercel** |

---

## 💻 Getting Started (Local Development)

### Prerequisites

- **Java 17+** and **Maven 3.9+**
- **Node.js 20+** and **npm**
- *(Optional)* **Docker** for Postgres + Redis via `docker-compose`

---

### 1️⃣ Clone the repository

```bash
git clone https://github.com/Prachi01Yadav/atomberg_portal.git
cd atomberg_portal
```

---

### 2️⃣ Configure environment files

**Backend** — copy the root template and adjust if needed:

```bash
cp .env.example .env
```

For local development the backend uses the **`dev` Spring profile** (H2 in-memory DB, mock integrations, jobs disabled). No Postgres required for a quick start.

**Frontend** — env files are pre-configured for localhost:

```bash
# frontend/.env.development (already included)
VITE_API_BASE_URL=http://localhost:8000/api/v1
VITE_WS_URL=ws://localhost:8000/ws
```

---

### 3️⃣ Start the backend (Spring Boot)

```bash
# From repo root — dev profile seeds demo users automatically
SPRING_PROFILES_ACTIVE=dev mvn -f backend/pom.xml spring-boot:run
```

Backend listens on **http://localhost:8000** · Health check at **/health**

<details>
<summary><strong>Optional: Postgres + Redis via Docker</strong></summary>

```bash
docker compose up -d postgres redis
# Then run with prod-like settings:
SPRING_PROFILES_ACTIVE=prod mvn -f backend/pom.xml spring-boot:run
```

</details>

---

### 4️⃣ Start the frontend (Vite)

```bash
cd frontend
npm install
npm run dev
```

Frontend dev server: **http://localhost:5173**

---

### 5️⃣ Run tests

```bash
# Backend (13+ unit/integration tests)
mvn -f backend/pom.xml test

# Frontend production build
cd frontend && npm run build
```

---

## 🔧 Environment Variables

### Backend (Render / `.env`)

| Variable | Description |
|---|---|
| `DATABASE_URL` | Postgres URL (`postgres://…` auto-converted to JDBC) |
| `REDIS_URL` | Redis connection string |
| `JWT_SECRET` | HS256 signing key (**min 32 chars**, required in prod) |
| `CORS_ORIGINS` | Comma-separated allowed origins for REST + WebSocket |
| `SPRING_PROFILES_ACTIVE` | `prod` on Render; `dev` locally |
| `AI_MODE` | `auto` · `mock` · `live` |
| `BLOCKCHAIN_MODE` | `mock` · `live` |
| `ANTHROPIC_API_KEY` | Required when AI mode resolves to `live` |

### Frontend (Vercel)

| Variable | Example |
|---|---|
| `VITE_API_BASE_URL` | `https://your-api.onrender.com/api/v1` |
| `VITE_WS_URL` | `wss://your-api.onrender.com/ws` |

---

## 👥 Demo Accounts

Seeded automatically when running with **`SPRING_PROFILES_ACTIVE=dev`**:

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@demo.com` | `Admin@123` |
| **Manager** | `manager1@demo.com` | `Mgr@123` |
| **Employee** | `emp1@demo.com` | `Emp@123` |

Additional demo users: `manager2@demo.com`, `emp2@demo.com` … `emp4@demo.com` (same employee password).

---

## 📡 API & Health

| Endpoint | Description |
|---|---|
| `GET /health` | Spring Actuator health check |
| `GET /api/v1/system/info` | Integration modes (AI, blockchain, SSO, email, Teams) |
| `POST /api/v1/auth/login` | Issue JWT access + refresh tokens |
| `WS /ws?token=<jwt>` | Real-time event stream |

All REST routes live under **`/api/v1/*`** — identical to the original FastAPI contract.

---

## 📄 License

Built for the **AtomQuest 1.0 Hackathon** (AtomBerg). See repository license for terms.

---

<p align="center">
  <strong>AtomQuest-Metrix</strong> · Spring Boot · React · PostgreSQL · Redis · Polygon · Claude<br/>
  <em>From hackathon prototype to production-grade cloud architecture.</em>
</p>
