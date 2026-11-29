# Current milestone: V0.1 – foundation
Status: **Completed and verified** (awaiting approval to commit and tag `v0.1.0`).

- [x] Verify Java 21 (`21.0.11` Temurin), Node (`v26.0.0`), Git (`2.54.0`) and Docker Compose (`v5.1.3`).
- [x] Initialize Spring Boot (`3.4.13`, Java 21, Maven) and React TypeScript (`React 19`, `Vite 8`, `Tailwind CSS 4`) apps.
- [x] Create root `.env.example` and `.gitignore`; copy `.env.example` to `.env` with local secrets (untracked).
- [x] Verify PostgreSQL 16 (`evolvia` database and `evolvia_app` user) is running and healthy.
- [x] Configure datasource (`application.yml`), Flyway (`V0_1__baseline.sql`), and JPA validation (`ddl-auto: validate`, `open-in-view: false`).
- [x] Expose only public `/actuator/health` (`show-details: never`); deny all other endpoints (`401` JSON) until implemented.
- [x] Configure restricted local CORS (`CORS_ALLOWED_ORIGINS=http://localhost:5173`) and frontend API client (`src/services/api.ts`) + Vite dev proxy.
- [x] Display real health status with loading/error/success states (`src/pages/HealthPage.tsx`) inside `AppShell`.
- [x] Run backend tests (`./mvnw verify` — 6/6 passing) and frontend lint/build (`npm run lint` 0 warnings/errors, `npm run build` passing); verify live endpoints via `curl`.
- [ ] Verify setup from README; commit and tag `v0.1.0` after user approval.

## Completed in V0.1
- Backend: `pom.xml` aligned to Java 21 + Spring Boot `3.4.13`; `application.yml`, `SecurityConfig`, `CorsConfig`, `GlobalExceptionHandler`, `ApiErrorResponse`, feature-based package layout, `V0_1__baseline.sql`, and 6 automated tests (`BackendApplicationTests`, `SecurityConfigTest`).
- Frontend: Tailwind CSS v4 + `@tailwindcss/vite`, `cn()` utility, `AppShell`, `HealthPage`, `DashboardPlaceholderPage`, `src/services/api.ts`, `src/types/api.ts`, Vite proxy, and clean `oxlint` + `vite build`.
- Infrastructure: Root `.gitignore`, `.env.example`, and local PostgreSQL 16 `evolvia` database verified.

## Known blockers / notes
- Local port `5432` was already occupied by an existing `postgres:16` Docker container (`postgres`), so the `evolvia` database and `evolvia_app` role were provisioned in that container rather than starting a second container via `docker compose up -d postgres`.
- Hosting provider selection for V0.9 deployment is still pending.

## Next milestone
V0.2 auth and profile; finalize migrations (`V1__schema.sql`) and security tests before implementation.
