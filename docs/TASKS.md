# Current milestone: V1.0 – Final Production Verification & Release
Status: **Ready for final release approval** (CI green on `5364d5d`, Render + Pages deployed & verified, Neon DB verified by user; awaiting user confirmation of JWT rotation + explicit approval for `v1.0.0` tag).

- [x] Phase A (009.1): Live Playwright Chromium E2E across `https://evolvia-careertwin-ai.pages.dev` (registration, login, keyboard nav, onboarding, 503 cold-start recovery, 401 auto-refresh, assessment answer preservation + submit, career/skill gaps, roadmap/AI prompt/task update/reload/regen, 2-tab restoration, cross-tab logout, `360px`/`390px`/`768px`/`1280px` responsive).
- [x] Phase B (009.1 / 009.3): Production Neon SQL verification manually completed by user (all expected Flyway migrations, `10` skills, `3` roles, `60` questions, `32` resources, zero duplicate active roadmaps).
- [x] Phase C/D (009.2 / 009.3): Layered IP + SHA-256 account + global auth rate limiting (`RateLimitingFilter.java`), proxy header stripping (`functions/api/[[path]].ts`), `StudentProfile` microsecond precision fix (`5364d5d`), GitHub Actions CI (`46737332215`) passing (`53/53` backend + `4/4` frontend), and live production `429` + `Retry-After` verification on both Render and Cloudflare Pages.
- [ ] Manual user action: Rotate `JWT_SECRET` in Render and revoke existing refresh tokens in Neon SQL Editor (pending user confirmation).
- [ ] Release tag: Create and push `v1.0.0` tag after explicit user approval.

## Completed milestones
- `v0.1.0`–`v0.9.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, rate limiting, and INR 0 cloud deployment prep.

## Next milestone
V2.0 (skill history reassessment loop, adaptive topic-level tracking, contextual mentor) — not started.
