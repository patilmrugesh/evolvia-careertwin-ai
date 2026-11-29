# Current milestone: V0.2 – authentication and student profiling
Status: **Implemented and verified** (awaiting review before commit and tag `v0.2.0`).

- [x] Preserve V0.1: verified clean Git status, committed V0.1, and tagged `v0.1.0`.
- [x] Update `AGENTS.md`, `docs/DATABASE.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, `README.md`, and `CHANGELOG.md` for V0.2.
- [x] Create Flyway migration `V1__schema.sql` (`users` with `role` + `CHECK` constraint, `student_profiles` with `full_name`, `college`, `branch`, `academic_year`, `interests`, `self_reported_skills`, `goals`, timestamps).
- [x] Implement `Role`, `User`, `UserRepository`, `JwtService`, `JwtAuthenticationFilter`, `AuthService`, `AuthController`, and updated `SecurityConfig`.
- [x] Implement `StudentProfile`, `StudentProfileRepository`, `ProfileRequest`, `ProfileResponse`, `ProfileService`, and `ProfileController` with strict ownership enforcement.
- [x] Build V0.2 frontend: `LandingPage`, `RegisterPage`, `LoginPage`, `OnboardingPage` (3-step), `DashboardPage` (powered by `GET /api/v1/profile`), `ProfileSettingsPage`, `AuthProvider` (in-memory JWT), and `ProtectedRoute`.
- [x] Run backend tests (`./mvnw verify -Dspring.profiles.active=test` — 17/17 passing), frontend `npm run lint` (0 warnings/errors), `npm run build`, and live PostgreSQL persistence verification.

## Completed in V0.1
- Tagged `v0.1.0` (`c4753e9`): Spring Boot 3.4.13 / Java 21, React 19 / Vite 8 / Tailwind CSS v4, PostgreSQL 16, Flyway baseline, Security + CORS, `/actuator/health` UI.

## Known blockers / notes
- Logout is client-side in V1 (clears in-memory JWT; token remains valid until 30-minute expiry).
- Page refresh clears the in-memory JWT and requires signing in again.
- Hosting provider selection for V0.9 deployment is still pending.

## Next milestone
V0.3 technical assessment (question bank, attempt locking, server-side scoring, no answer-key leakage).
