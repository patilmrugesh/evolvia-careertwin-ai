# Evolvia – CareerTwin AI
Career intelligence for engineering students. Evolvia is an adaptive, mastery-driven Career Digital Twin platform (*Same career. Different students. Different journeys. Continuous evolution.*). Current status: **V1.0 Phase A pre-deployment ready** (`v0.9.0` baseline hardened with Spring Boot 3.5.16 / Java 21, `pgjdbc 42.7.15`, PostgreSQL 16, Flyway `V0_1`–`V6`, HttpOnly refresh-token rotation + CSRF protection, idempotent roadmap creation, 512 MB Docker + Neon + Cloudflare Pages INR 0 blueprint).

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
- **Frontend**: `cd frontend && npm run lint && npm run build`

Stop the database with `docker compose stop`; do not delete volumes unless intentionally resetting data.

## Documentation
See `docs/SRS.md`, `docs/ARCHITECTURE.md`, `docs/DATABASE.md`, `docs/API.md`, `docs/ROADMAP.md`, `docs/TASKS.md`, and root `AGENTS.md`.
