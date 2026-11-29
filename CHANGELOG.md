# Changelog

## [Unreleased]
### Added (V0.2 – Authentication & Student Profiling)
- Flyway migration `V1__schema.sql` adding `users` (with `role` `CHECK ('STUDENT','TPO','ADMIN')`, default `STUDENT`) and `student_profiles` (`full_name`, `college`, `branch`, `academic_year`, `interests`, `self_reported_skills`, `goals`, `created_at`, `updated_at`).
- Backend authentication (`com.evolvia.backend.user`, `com.evolvia.backend.auth`):
  - `POST /api/v1/auth/register` (BCrypt strength 12, lowercase email normalization, duplicate email `409`, `STUDENT`-only registration with `403` on privileged role attempts).
  - `POST /api/v1/auth/login` (HS256 JWT via `jjwt` 0.12.6, 30-minute TTL, `401` on invalid credentials).
  - `JwtAuthenticationFilter` and `@EnableMethodSecurity` role-based foundation.
- Backend student profile (`com.evolvia.backend.profile`):
  - `GET /api/v1/profile` (`200` or `404` if not yet created) and `PUT /api/v1/profile` (upsert with ownership derived from JWT principal, tag normalization, server-managed timestamps).
- Frontend V0.2 SaaS UI:
  - `LandingPage`, `RegisterPage`, `LoginPage`, 3-step `OnboardingPage`, protected `DashboardPage` (powered by `GET /api/v1/profile`), `ProfileSettingsPage`, `AuthProvider` (in-memory JWT only), `ProtectedRoute`, and reusable UI components (`Button`, `Input`, `Card`, `Badge`, `TagInput`).
- Automated tests: 17 backend tests passing (`BackendApplicationTests`, `SecurityConfigTest`, `AuthControllerTest`, `ProfileControllerTest`) and clean frontend `oxlint` + `vite build`.

## [0.1.0] - 2026-11-29
### Added (V0.1 – Project Foundation)
- Root `.gitignore`, `.env.example`, Spring Boot 3.4.13 / Java 21 foundation, PostgreSQL 16 + Flyway `V0_1__baseline.sql`, Security + CORS, React/TypeScript/Vite/Tailwind v4 health UI, and 6 baseline tests.
