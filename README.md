# Evolvia – CareerTwin AI
Career intelligence for engineering students. Evolvia is an adaptive, mastery-driven Career Digital Twin platform (*Same career. Different students. Different journeys. Continuous evolution.*). Current status: **V0.5 implemented** (PostgreSQL 16, Spring Boot 3.4.13 / Java 21, Flyway `V0_1`–`V5`, JWT auth, student profiling, 60-MCQ skill assessment engine, career recommendations & skill-gap intelligence, personalized learning roadmaps, 32-resource curated catalogue, deterministic AI tutoring prompts, and integrated dashboard).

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
