# Changelog

## [Unreleased]
### Added (V0.1 – Project Foundation)
- Root `.gitignore` and `.env.example` for environment variable management without committing secrets.
- Backend foundation in `backend/` using Java 21 LTS, Spring Boot `3.4.13`, and Maven:
  - Feature-based modular monolith package structure under `com.evolvia.backend`.
  - `application.yml` with env-var-driven PostgreSQL datasource, HikariCP, Flyway, JPA `ddl-auto: validate`, `open-in-view: false`, and restricted Actuator health exposure.
  - `V0_1__baseline.sql` Flyway baseline migration.
  - `SecurityConfig` (stateless, CSRF disabled, `/actuator/health` public, all other routes `401` JSON) and `CorsConfig` (`CORS_ALLOWED_ORIGINS`).
  - `GlobalExceptionHandler` and `ApiErrorResponse` matching `docs/API.md`.
  - Automated tests (`BackendApplicationTests`, `SecurityConfigTest`: 6 tests passing).
- Frontend foundation in `frontend/` using React 19, TypeScript, Vite 8, Tailwind CSS v4, and React Router:
  - `AppShell`, `HealthPage` (live `/actuator/health` connectivity with loading/error/retry states), and `DashboardPlaceholderPage`.
  - Centralized API client (`src/services/api.ts`), typed error/health contracts (`src/types/api.ts`), `cn()` utility (`src/lib/utils.ts`), and Vite dev proxy.

### Documentation
- Updated `docs/TASKS.md`, `docs/ARCHITECTURE.md`, and `README.md` with verified V0.1 setup and decisions.
