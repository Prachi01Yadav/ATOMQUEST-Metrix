# AtomQuest 1.0 · Goal Setting & Tracking Portal

[![FastAPI](https://img.shields.io/badge/API-FastAPI-009688?style=flat&logo=fastapi)](https://fastapi.tiangolo.com/)
[![React](https://img.shields.io/badge/UI-React%2018-61DAFB?style=flat&logo=react)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/lang-TypeScript-3178C6?style=flat&logo=typescript)](https://www.typescriptlang.org/)
[![Docker](https://img.shields.io/badge/deploy-Docker-2496ED?style=flat&logo=docker)](https://www.docker.com/)



Full-stack **goal setting and quarterly tracking** web portal built for the **AtomQuest 1.0** hackathon (AtomBerg). It covers **Phase 1 & 2 must-haves**, **Phase 3 roles**, **Phase 4 reporting & governance**, **Section 5 bonus features**, plus three product pillars: **AI-assisted goals**, **blockchain-backed audit trail**, and **real-time updates**.

**Working demo**:  https://atomberg-web.onrender.com

**Author / contributor:** [@Prachi01Yadav](https://github.com/Prachi01Yadav) 

>**Clone**
> ```bash
> git clone https://github.com/Prachi01Yadav/atomberg_portal.git
> cd atomberg_portal
> ```

---

## Table of contents

1. [What this project is (plain English)](#what-this-project-is-plain-english)
2. [Problem → solution](#problem--solution)
3. [Roles & product journey](#roles--product-journey)
4. [Architecture](#architecture)
5. [Goal lifecycle](#goal-lifecycle)
6. [How a request flows](#how-a-request-flows)
7. [Technology stack](#technology-stack)
8. [Integrations: mock vs live](#integrations-mock-vs-live)
9. [Why it stands out](#why-it-stands-out)
10. [Feature matrix (BRD + bonuses)](#feature-matrix-brd--bonuses)
11. [Implementation map](#implementation-map)
12. [Business rules (server-enforced)](#business-rules-server-enforced)
13. [Getting started](#getting-started)
14. [Quick reference (URLs & Compose)](#quick-reference-urls--compose)
15. [Environment variables](#environment-variables)
16. [Demo accounts](#demo-accounts)
17. [Judge / presentation pack](#judge--presentation-pack)
18. [API documentation](#api-documentation)
19. [Security](#security)
20. [Cost & deployment notes](#cost--deployment-notes)
21. [Publishing / cloning notes](#publishing--cloning-notes)
22. [License](#license)

---

## What this project is (plain English)

**AtomQuest is a web application for running structured quarterly goals in an organization.** Employees maintain a **weighted goal sheet** (what they will achieve, how success is measured, and how important each goal is). Managers **approve or return** sheets and review **quarterly check-ins** with structured feedback. Admins configure **cycles**, manage **users**, export **reports**, and inspect **audit trails** when exceptions occur.

On top of that core loop, the same codebase can show **AI suggestions**, **live dashboard updates**, **scheduled reminders and escalations**, and **tamper-evident anchoring** (mock or live blockchain), controlled entirely through environment toggles.

| Area | What happens for users |
|------|-------------------------|
| **Goal sheets** | Structured fields: thrust area, title, description, unit of measure (UoM), target, weightage |
| **Fair weighting** | Goals in a cycle sum to **100%**, each goal **≥ 10%**, at most **8** goals — enforced **server-side** |
| **Manager gate** | Approve / return / controlled edits; approved goals become **locked** |
| **Quarterly check-ins** | Actuals vs plan per quarter; scoring formulas documented in UI and computed in services |
| **Shared goals** | Push KPIs to recipients who mainly edit **weightage** while actuals stay aligned |
| **Operations** | Background workers send email & Teams cards with deep links; escalation rules can fire automatically |

---

## Problem → solution

| Without a dedicated portal | With AtomQuest |
|---------------------------|----------------|
| Goals scatter across spreadsheets, decks, and email | One **system of record** for goals and check-ins |
| Weight rules become debates every quarter | **Validated automatically** on submit |
| Approvals are inconsistent | Standard approve / return / audit-friendly flows |
| Post-lock edits are invisible | **Admin unlock** + audit + optional verification UI |
| Leadership repeats basic status questions | Dashboards, analytics, exports, reminders |

---

## Roles & product journey

```mermaid
flowchart LR
  subgraph people["People"]
    E["Employee"]
    M["Manager / L1"]
    A["Admin / HR"]
  end

  E -->|"Draft & submit goals"| Portal["AtomQuest Portal"]
  M -->|"Approve, check-ins, team view"| Portal
  A -->|"Cycles, users, reports, audit"| Portal

  Portal --> API["FastAPI backend"]
```

| Role | Primary responsibilities | Outcomes |
|------|-------------------------|----------|
| **Employee** | Draft/submit goals; complete quarterly check-ins | Clear commitments tied to thrust areas |
| **Manager** | Approve or return; coach via check-ins; team dashboards | Fair standards and faster review cycles |
| **Admin / HR** | Configure cycles & users; analytics & exports; governance | Operational control without spreadsheet chaos |

---

## Architecture

### Visual overview (SVG)

![Architecture diagram — AtomQuest system overview](docs/architecture.svg)

If the preview does not render, open [`docs/architecture.svg`](docs/architecture.svg) directly.

### Logical architecture (Docker + optional cloud APIs)

```mermaid
flowchart TB
  subgraph client["Users"]
    Browser["Web browser"]
    Teams["Microsoft Teams / Email"]
  end

  subgraph compose["Docker Compose stack"]
    FE["Frontend — React SPA (nginx)"]
    BE["Backend — FastAPI :8000"]
    PG["PostgreSQL 15"]
    RD["Redis 7"]
    CW["Celery worker"]
    CB["Celery Beat"]
  end

  subgraph external["Optional integrations"]
    Claude["Anthropic Claude"]
    Chain["Polygon Amoy"]
    Entra["Microsoft Entra ID + Graph"]
    SMTP["SMTP"]
    WH["Teams webhook"]
  end

  Browser -->|"REST + JWT"| FE
  FE -->|"API"| BE
  Browser <-->|"WebSocket"| BE

  BE --> PG
  BE --> RD
  CW --> RD
  CB --> RD
  CW --> PG

  BE -.->|"AI live"| Claude
  BE -.->|"chain live"| Chain
  BE -.->|"SSO live"| Entra
  CW -.->|"mail"| SMTP
  CW -.->|"cards"| WH

  Teams -.->|"Deep links"| Browser
```

### Compose services

| Service | Role |
|--------|------|
| `postgres` | Primary database (PostgreSQL 15) |
| `redis` | Cache, WebSocket pub/sub fan-out, Celery broker |
| `backend` | FastAPI + Uvicorn |
| `celery-worker` | Async notifications and tasks |
| `celery-beat` | Scheduled escalations + quarter reminders |
| `frontend` | Static SPA served via nginx |

Local development may use **SQLite** instead of Postgres (see `start.ps1` and `DATABASE_URL` in `.env.example`).

---

## Goal lifecycle

```mermaid
stateDiagram-v2
  [*] --> Draft
  Draft --> Submitted: Employee submits\n(server validates weights)
  Submitted --> Locked: Manager approves
  Submitted --> Draft: Manager returns
  Locked --> Draft: Admin unlock (audited)
  Locked --> CheckIn: Quarter window open
  CheckIn --> Locked: Window closes / admin override
```

1. **Draft** — employee edits within validation rules.  
2. **Submitted** — server enforces totals, minimum weights, caps, and related constraints.  
3. **Locked** — stable baseline for quarterly tracking.  
4. **Admin unlock** — rare corrections with governance logging.  
5. **Check-ins** — quarter windows from cycle dates; optional admin **force-open**.

---

## How a request flows

```mermaid
sequenceDiagram
  participant U as User browser
  participant FE as React app
  participant BE as FastAPI
  participant DB as PostgreSQL
  participant R as Redis
  participant CB as Celery Beat
  participant W as Celery worker

  U->>FE: Save / submit action
  FE->>BE: HTTPS + JWT
  BE->>DB: Persist goals / check-ins
  BE->>R: Cache AI / publish WS event
  BE-->>FE: JSON response
  BE-->>FE: Optional realtime toast

  Note over CB,W: Scheduled / async work
  CB->>W: Trigger job (escalation / reminder)
  W->>DB: Load rules & recipients
  W-->>U: Email / Teams (when configured)
```

---

## Technology stack

| Layer | Choice |
|-------|--------|
| **Frontend** | React 18, Vite, TypeScript (strict), TailwindCSS, Radix UI, TanStack Query, Axios + JWT refresh, Zustand, Recharts, Lucide icons |
| **Backend** | Python 3.11, FastAPI, Pydantic v2, SQLAlchemy 2.0 async, Alembic |
| **Auth** | JWT (`python-jose`), bcrypt (`passlib`), route-level role guards |
| **Database** | PostgreSQL 15 (`asyncpg`) in Docker; SQLite (`aiosqlite`) for lightweight demos |
| **Realtime** | FastAPI WebSockets + Redis pub/sub |
| **Jobs** | Celery 5 + Redis; Beat for schedules |
| **AI** | Anthropic SDK (Claude family per config), Redis-cached responses, mock fallback |
| **Blockchain** | SHA-256 anchoring; Polygon Amoy when live; mock file ledger for demos |
| **Integrations** | SMTP (FastAPI-Mail patterns), Teams MessageCard webhooks, Entra OAuth + MS Graph |

---

## Integrations: mock vs live

| Integration | Mock / demo behavior | Live behavior |
|-------------|---------------------|---------------|
| **AI** | Deterministic suggestions | Anthropic API + Redis cache |
| **Blockchain** | File-backed ledger | Polygon Amoy transactions |
| **SSO** | Mock Entra picker | OAuth code exchange + Graph sync |
| **Email** | Logged / JSONL traces | SMTP delivery |
| **Teams** | Logged | Incoming webhook cards + deep links |

The UI reads **`GET /api/v1/system/info`** (`ai_mode`, `blockchain_mode`, `sso_mode`, `email_mode`, `teams_mode`) so demos always show whether integrations are live.

---

## Why it stands out

| Differentiator | Why it matters |
|----------------|----------------|
| **Governance-first core** | Locks, audits, admin unlock, and exports—not only CRUD forms |
| **Innovation pillars that ship** | AI + realtime + blockchain hooks are wired to real routes and UI badges |
| **Enterprise realism** | Optional Entra SSO and Teams/email ops paths |
| **Operational completeness** | Celery Beat drives reminders and escalations like real programs |
| **Judge-friendly transparency** | `/docs`, `/health`, SVG architecture, BRD→file matrix below |

---

## Feature matrix (BRD + bonuses)

### Phase 1 — Goal creation & approval

| Requirement | Implementation summary |
|-------------|-------------------------|
| Employee goal sheet (thrust area, title, description, UoM, target, weightage) | `frontend/pages/employee/GoalSheet.tsx`, `GoalForm.tsx`; `POST/PATCH /api/v1/goals` |
| UoM types: numeric min/max, timeline, zero-based | `UoMType` enum; scoring in `goal_service.compute_checkin_score` |
| Total weightage = 100%, min 10% per goal, max 8 goals | `goal_service.validate_goals_for_submission`; Pydantic `GoalCreate`; UI `WeightageValidator` + server validation panel |
| Manager approve / return / inline edit | `approval_service.py`, `ApprovalView.tsx`, `POST .../approve`, `.../return`, edit-and-approve flow |
| Lock on approval; admin unlock | Status `locked`; `POST /api/v1/admin/goals/{id}/unlock`; picker `GET /admin/goals/locked` |
| Shared goals (push KPI; recipients edit weightage only; sync actuals) | `shared_goal_service.py`, `SharedGoalsPush.tsx`, linked check-ins |

### Phase 2 — Check-ins & schedule

| Requirement | Implementation summary |
|-------------|-------------------------|
| Quarterly actuals vs planned, status per goal | `CheckinPage.tsx`, `ManagerCheckinView.tsx`, `checkins` API |
| Manager structured feedback | Manager comment on check-in rows + chips |
| Score formulas (tracking only) | Documented in UI (`FormulaLegend`); logic in `goal_service.py` |
| Quarter windows from cycle dates (UTC) | `cycle_service.py`; `GET /checkins/window` |
| Admin force-open window | Query flag `force_open`; checkbox for admin on check-in page |

### Phase 3 — Roles

| Role | Capabilities (high level) |
|------|-------------------------|
| **Employee** | CRUD drafts, submit sheet, check-ins on locked goals, dashboards |
| **Manager** | Team summary, approvals, check-ins, shared push, AI risk panel |
| **Admin** | Cycles, users (CRUD), audit log, escalations, notifications log, analytics, reports, goal unlock |

### Phase 4 — Reporting & governance

| Deliverable | Implementation |
|-------------|----------------|
| Achievement export CSV / Excel | `GET /api/v1/reports/achievement`; openpyxl styling |
| Completion dashboard | `GET /api/v1/reports/completion-dashboard` |
| Employee check-in drill-down matrix | `GET /api/v1/reports/employee-checkin-matrix`; Admin dashboard table |
| Audit trail post-lock | `audit_service.py`; Admin audit UI + blockchain verify |

### Section 5 — Bonuses

| Feature | Notes |
|---------|--------|
| **Microsoft Entra ID** | Mock SSO picker + `POST /sso/callback`; live path exchanges code, calls Graph `/me`, `/me/manager`, `/me/memberOf`, optional group→role mapping (`azure_*_group_id`). `GET /api/v1/sso/config` for diagnostics. |
| **Email & Teams** | `notification_service.py`; mock writes JSONL; live SMTP / webhook. Goal-specific deep links via `APP_BASE_URL`. |
| **Escalations** | DB rules; Celery daily run + `POST /escalations/run`; admin log + resolve |
| **Quarter-open reminders** | `reminder_service.py` + Beat + `POST /reminders/checkins/run` |
| **Analytics** | QoQ trends, goal distribution, completion heatmap, **manager effectiveness** (`GET /analytics/manager-effectiveness`) |

### Product pillars (deepening hooks)

| Area | What it does |
|------|----------------|
| **AI** | Score goal quality, parse natural language to fields, team risk analysis, check-in insights (`app/services/ai_service.py`, `api/v1/ai.py`) |
| **Blockchain** | Hash on approve / audit events; verify endpoint + UI badge (`blockchain_service.py`, `BlockchainBadge.tsx`) |
| **Realtime** | WS events for submit/approve/check-in/escalation (`websocket_manager`, `NotificationToast`, dashboard refresh) |

---

## Implementation map

### Backend (`backend/app/`)

| Path | Responsibility |
|------|----------------|
| `main.py` | App factory, CORS, lifespan, router mounting, `/health` |
| `core/` | Settings, async DB engine/sessions, JWT/passwords, Redis, WebSocket manager |
| `models/` | Users, cycles, goals, check-ins, audit, escalations, shared links |
| `schemas/` | Pydantic request/response models |
| `api/v1/` | Routers: `auth`, `users`, `cycles`, `goals`, `approvals`, `checkins`, `shared_goals`, `reports`, `analytics`, `admin`, `escalations`, `notifications`, `sso`, `system`, `ai`, `blockchain`, `websocket`, `reminders` |
| `services/goal_service.py` | Validation, scoring formulas |
| `services/approval_service.py` | Approve/return/inline edit, re-approval audit |
| `services/audit_service.py` | Post-lock change records + chain hash |
| `services/ai_service.py` | Claude calls + Redis cache + fallbacks |
| `services/blockchain_service.py` | Mock file ledger or live chain writes |
| `services/notification_service.py` | Email, Teams, deep links |
| `services/escalation_service.py` | Rule evaluation |
| `services/reminder_service.py` | Quarter-open check-in emails |
| `services/azure_ad_service.py` | Live SSO token exchange + Graph profile sync |
| `services/report_service.py` | CSV/XLSX, dashboards, heatmap, employee matrix |
| `tasks/` | Celery app, escalation beat, notification tasks, reminder tasks |
| `contracts/` | Solidity source + `abi.json` |
| `seed.py` | Idempotent demo users, cycle, sample goals |

### Frontend (`frontend/src/`)

| Area | Files |
|------|--------|
| Routing / layout | `App.tsx`, `components/AppLayout.tsx` (sidebar, role nav, **System mode** badges) |
| Auth | `lib/auth.tsx`, `lib/api.ts`, `Login.tsx`, `SSOMock.tsx` |
| Realtime | `lib/websocket.ts`, `NotificationToast.tsx` |
| Employee | `employee/GoalSheet.tsx`, `GoalForm.tsx`, `CheckinPage.tsx`, `EmployeeDashboard.tsx` |
| Manager | `manager/TeamDashboard.tsx`, `ApprovalView.tsx`, `ManagerCheckinView.tsx`, `RiskPanel.tsx`, `SharedGoalsPush.tsx` |
| Admin | `admin/*` (dashboard, cycles, users, audit, escalations, notifications) |
| Cross-role | `AnalyticsPage.tsx`, `ReportsPage.tsx` |
| Utilities | `WeightageValidator.tsx`, `BlockchainBadge.tsx`, `formatApiError.ts` |

---

## Business rules (server-enforced)

- Weighted goals for one employee in one cycle sum to **100%** (±0.01).
- Each goal weight **≥ 10%**, **≤ 8** goals per cycle.
- Only **draft** goals are submitted in bulk; submission runs full validation.
- **Locked** goals cannot be edited except via **admin unlock** (audited).
- **Shared** copies: only **weightage** editable by recipient.
- Check-ins respect **quarter window** unless `force_open` or admin UI override.
- Scores are computed per UoM; weighted rollup uses latest quarter with data (see report/analytics code paths).

---

## Getting started

### Option A — Docker (recommended for demos)

```bash
cp .env.example .env
# Edit .env (secrets, CORS, integration modes)
docker compose up --build
```

### Option B — Windows local (SQLite + Vite)

```powershell
.\start.ps1
```

Typical ports: API **8000**, UI **5173** or **5174** (see terminal output). Align `CORS_ORIGINS` and `APP_BASE_URL` with your Vite origin.

---

## Quick reference (URLs & Compose)

| Surface | URL |
|---------|-----|
| Frontend (Compose) | http://localhost |
| Backend API | http://localhost:8000 |
| Swagger UI | http://localhost:8000/docs |
| Health | http://localhost:8000/health |

Visiting only `http://localhost:8000/` returns `{"detail":"Not Found"}` by design—use `/docs` or `/health`.

---

## Environment variables

Copy `.env.example` to `.env`. Important groups:

| Group | Purpose |
|-------|---------|
| `SECRET_KEY`, JWT settings | Token signing |
| `DATABASE_URL` | Postgres (Docker) or SQLite (local) |
| `REDIS_URL`, Celery URLs | Cache, broker, WebSocket pub/sub |
| `ANTHROPIC_API_KEY` | Empty → AI **mock**; set → **live** Claude |
| `BLOCKCHAIN_MODE`, Polygon vars | `mock` vs live Amoy |
| `SSO_MODE`, `AZURE_*` | Mock picker vs Entra + Graph |
| Mail / `TEAMS_WEBHOOK_URL` | Empty → logged notifications |
| `APP_BASE_URL` | Links inside email/Teams cards |
| `CORS_ORIGINS` | Must include your frontend origin |

Never commit `.env` — it stays in `.gitignore`.

---

## Demo accounts

| Role | Email | Password |
|------|-------|----------|
| Admin | admin@demo.com | Admin@123 |
| Manager | manager1@demo.com | Mgr@123 |
| Manager | manager2@demo.com | Mgr@123 |
| Employee | emp1@demo.com … emp4@demo.com | Emp@123 |

SSO mock: login → **Microsoft Entra ID** → picker page.

---

## API documentation

Interactive OpenAPI lives at **`GET /docs`** when the backend runs.

Handy probe: **`GET /api/v1/system/info`** exposes integration modes for demos and screenshots.

---

## Security

- JWT access + refresh tokens; bcrypt password hashes.
- Role-based FastAPI dependencies protect routes.
- Employees scoped to own data; managers to direct reports; admin routes explicit.
- Pydantic validates payloads; heavy FK usage for goals/check-ins.
- Secrets only via environment variables.

---

## Cost & deployment notes

- **Mock modes** avoid billable APIs during development (AI, chain, mail, Teams).
- **Redis TTL** on AI responses reduces duplicate Claude calls.
- **SQLite** keeps laptop demos lightweight; **Postgres** in Compose mirrors production.
- Cloud layout: static frontend + containerized API + managed Postgres + Redis; set `CORS_ORIGINS` and `APP_BASE_URL` to public URLs.

---

``
## License

This project is submitted as part of **AtomQuest Hackathon 1.0**.

---

**Product:** AtomBerg / AtomQuest Goal Portal · **Docs:** [`docs/PROJECT_EXPLAINED.md`](docs/PROJECT_EXPLAINED.md), [`docs/architecture.svg`](docs/architecture.svg)
