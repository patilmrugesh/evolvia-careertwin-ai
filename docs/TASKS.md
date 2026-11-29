# Current milestone: V1.0 Stage 1 Release — Phase A Pre-Deployment Preparation
Status: **Pre-deployment checks complete; awaiting deployment approval**.

- [x] Phase A1–A2: Verified `v0.9.0` baseline (`bec6081`); upgraded Spring Boot `3.5.16` + `pgjdbc 42.7.15`; verified `DaoAuthenticationProvider` unused.
- [x] Phase A3–A5: Made duplicate `POST /api/v1/roadmaps` idempotent (`200 OK`, zero unnecessary archives); increased proxy/client timeouts to `55s`/`60s` and preserved sessions on transient `503`/`504`.
- [x] Phase A6–A9: Verified private repo support, Neon `FLYWAY_DB_URL` direct vs `DB_URL` pooled config, clean disposable DB (`10` skills, `3` roles, `60` questions, `32` resources, `0` synthetic students), and `docker compose --profile fullstack`.
- [x] Phase A10–A11: Final regression (`48/48` backend, `oxlint` + `vite build`, live Playwright E2E), docs updated, pre-deployment report ready.

## Completed milestones
- `v0.1.0`–`v0.5.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps & integrated dashboard.

## Next milestone
V1.0.0 stable presentation MVP release.
