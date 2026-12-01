# Evolvia – CareerTwin AI
Career intelligence for engineering students. Evolvia is an adaptive, mastery-driven Career Digital Twin platform (*Same career. Different students. Different journeys. Continuous evolution.*). Current status: **V1.0 Production Candidate** (Java 21 / Spring Boot 3.5.16, PostgreSQL 16, Flyway `V0_1`–`V6`, React 19 / TypeScript / Vite 8 / Tailwind CSS v4, HttpOnly refresh-token rotation + CSRF protection, deterministic scoring, personalized roadmaps, and template-based AI study prompts).

## Live Deployment (INR 0 Free Tier)
- **Frontend (Cloudflare Pages + Same-Origin Proxy)**: https://evolvia-careertwin-ai.pages.dev
- **Backend API (Render Free Docker Web Service)**: https://evolvia-backend-wejf.onrender.com
- **Database**: Neon PostgreSQL 16

> **Cold-start note**: Render's free tier spins down after 15 minutes of inactivity. The first request after idle may take 30–50 seconds while the backend wakes up; the UI displays a friendly waking-up message and retries safe read requests automatically without clearing your session or form inputs.

## Prerequisites
- Java 21 LTS (e.g., Temurin 21)
- Node.js LTS & npm
- Git
- Docker & Docker Compose

## Local Setup

From repository root:
```sh
cp .env.example .env
# Edit .env and set POSTGRES_PASSWORD, DB_PASSWORD (same value), and JWT_SECRET.
docker compose up -d postgres
docker compose ps
```
> **Note:** If port `5432` is already bound by an existing local PostgreSQL 16 container, create the `evolvia` database and `evolvia_app` user there with the same credentials as `.env`.

Generate a JWT secret with `openssl rand -base64 32`.

### Start Backend
If multiple JDKs are installed, ensure `JAVA_HOME` points to Java 21:
```sh
set -a
. ./.env
set +a
cd backend
./mvnw spring-boot:run
```
Verify health:
```sh
curl -i http://localhost:8080/actuator/health
# Expected: HTTP/1.1 200 ... {"status":"UP"}
```

### Start Frontend
In another terminal from repository root:
```sh
set -a
. ./.env
set +a
cd frontend
npm install
npm run dev
```
Vite proxies `/actuator` and `/api` to `http://localhost:8080` during local development (`vite.config.ts`) and reads `VITE_API_BASE_URL` when configured. Never prefix secrets with `VITE_`. Open `http://localhost:5173`.

## Tests & Builds
- **Backend**: `cd backend && ./mvnw verify -Dspring.profiles.active=test`
- **Frontend**: `cd frontend && node --test tests/api-cold-start.test.ts && npm run lint && npm run build`

## Local Presentation Fallback (Docker Compose)
```sh
cp .env.example .env
# Edit .env with POSTGRES_PASSWORD, DB_PASSWORD, JWT_SECRET
docker compose --profile fullstack up --build -d
# Frontend: http://localhost:3000 | Backend: http://localhost:8080 | DB: 5432
```

Stop the database with `docker compose stop`; do not delete volumes unless intentionally resetting data.

## Documentation
See `docs/SRS.md`, `docs/ARCHITECTURE.md`, `docs/DATABASE.md`, `docs/API.md`, `docs/ROADMAP.md`, `docs/TASKS.md`, and root `AGENTS.md`.
