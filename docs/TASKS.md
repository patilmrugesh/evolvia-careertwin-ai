# Current milestone: V0.9 – production readiness & zero-cost deployment prep
Status: **Implemented and verified; awaiting release approval**.

- [x] Phase A: Verify `v0.5.0` baseline, configs, Java 21, and regression suite.
- [x] Phase B–C: Implement `V6__refresh_tokens.sql`, `RefreshTokenService` (SHA-256 hashes, single-use rotation, family reuse detection, logout), `RateLimitingFilter` (`429`), security headers, and `npm audit` (0 vulns).
- [x] Phase D: Serialize concurrent initial roadmap creation (`findByIdForUpdate`), verify competency regression and 32 resource URLs.
- [x] Phase E–G: Add `application-prod.yml` / `application-dev.yml`, `RequestLoggingFilter` (`X-Request-Id`), Actuator liveness/readiness probes, and PostgreSQL 16 backup/restore drill.
- [x] Phase H–K: Frontend persistent session restoration + `BroadcastChannel` cross-tab logout + cold-start timeout handling, 512 MB Dockerfiles (296.5 MiB measured), Cloudflare Pages Functions proxy, `render.yaml`, `.github/workflows/ci.yml`.
- [x] Phase L–O: Live Playwright E2E (reload + logout + 2 students), 46/46 backend tests, `oxlint` + `vite build`, all docs updated.

## Completed milestones
- `v0.1.0`–`v0.5.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps & integrated dashboard.

## Next milestone
V1.0.0 stable presentation MVP release.
