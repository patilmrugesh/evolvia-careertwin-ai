# Current milestone: V1.0 – Final Production Verification & Release
Status: **Code & local verification complete; pushing candidate commits for live production verification (awaiting user approval before `v1.0.0` tag)**.

- [x] Phase A: Baseline verification (`v0.9.0` `bec6081` intact; 6 post-V0.9 commits reviewed; live Render + Cloudflare Pages health verified).
- [x] Phase B: Cold-start UX (`502`/`503`/`504` friendly waking-up message, bounded `GET` retries, non-retry on writes, session preservation on transient refresh failure, `navigator.locks` expired-token fix).
- [x] Phase C: UI & branding consistency (`AppShell`, `LandingPage`, `LoginPage`, `HealthPage`, retry buttons on `DashboardPage` and `CareerIntelligencePage`).
- [x] Phase E (code): Switched `server.forward-headers-strategy` to `native` (Tomcat `RemoteIpValve`).
- [x] Phase G (local): Backend `48/48` passing (`./mvnw verify -Dspring.profiles.active=test`), Frontend `4/4` cold-start tests + `oxlint` (0 warnings/errors) + `vite build`.
- [x] Phase A (009.1): Live Playwright Chromium E2E across `https://evolvia-careertwin-ai.pages.dev` (registration, login, keyboard nav, onboarding, 503 cold-start recovery, 401 auto-refresh, assessment answer preservation + submit, career/skill gaps, roadmap/AI prompt/task update/reload/regen, 2-tab restoration, cross-tab logout, `360px`/`390px`/`1280px` responsive; fixed `768px` header nav breakpoint `md` → `lg`).
- [x] Phase B (009.1): API-verified `3` roles, `10` skills, `60` questions, profiles, attempts, competencies, and roadmaps; Neon SQL Editor read-only verification queries documented in release report.
- [x] Phase C (009.1): Git history secret audit (`0` leaked secrets), `.env` + `secret.md` ignored, `npm audit --omit=dev` (`0` vulnerabilities); JWT rotation + refresh-family revocation procedure provided for user execution in Render/Neon.
- [x] Phase D (009.1) & Security Closure (009.2): Integrated `node --test tests/api-cold-start.test.ts` into `.github/workflows/ci.yml` (`Node 24`), implemented layered IP + SHA-256 account + global auth rate limiting (`RateLimitingFilter.java`) and proxy header stripping (`functions/api/[[path]].ts`), verified `./mvnw verify` (**53/53**) and `npm test && npm run lint && npm run build` (**4/4**).
- [ ] Phase F (009.2): Push security closure commits, verify CI + Render/Pages deployment & bounded production `429` check, then await explicit user approval before tagging `v1.0.0`.

## Completed milestones
- `v0.1.0`–`v0.9.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, rate limiting, and INR 0 cloud deployment prep.

## Next milestone
V2.0 (skill history reassessment loop, adaptive topic-level tracking, contextual mentor) — not started.
