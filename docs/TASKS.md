# Current milestone: V0.4 – career recommendation and skill-gap engine
Status: **Implemented, verified, and released (`v0.4.0`)**.

- [x] Validate `v0.3.0` and run V0.1–V0.3 regression suite (25/25 passing).
- [x] Implement `CompetencyResolutionService` and `StudentSkillScoreRepository.findSubmittedScoresForUserOrderByLatest` (single `JOIN FETCH` query, `submittedAt DESC, attempt.id DESC`, `STARTED` excluded, `UNKNOWN` vs `MEASURED 0.00`).
- [x] Implement `SkillGapService` (`achievement`, `weightedContribution`, `assessmentCoverage`, `measuredMatch`, `coverageAdjustedScore`, `gap`, `priority`, catalogue validation, deterministic sorting).
- [x] Implement `CareerRecommendationService` (60% coverage heuristic, `SUFFICIENT_EVIDENCE` vs `INSUFFICIENT_EVIDENCE`, deterministic ranking, separate `interestAligned`, explainable summaries).
- [x] Expose `GET /api/v1/recommendations` and `GET /api/v1/skill-gaps/{roleId}` with ownership/auth checks.
- [x] Build frontend `CareerIntelligencePage` (`/careers`), `SkillGapDetailPage` (`/careers/:roleId/gaps`), Recharts comparison & current-vs-required charts, and updated `DashboardPage` + responsive `AppShell`.
- [x] Write and run unit & integration tests (`./mvnw verify -Dspring.profiles.active=test` — 34/34 passing), frontend `oxlint` + `vite build`, and Playwright Chrome E2E verification with 2 distinct students.

## Completed milestones
- `v0.1.0`: Foundation, Docker PostgreSQL 16, Flyway baseline, Security + CORS, Health UI.
- `v0.2.0`: JWT auth (`STUDENT` role), BCrypt, student profile CRUD, onboarding & dashboard UI.
- `v0.3.0`: Flyway `V2`+`V3` (3 roles, 10 skills, 60 MCQs), server-graded assessment engine, Recharts results & history.

## Next milestone
V0.5 personalized roadmap generation and integrated student dashboard (`POST /api/v1/roadmaps`, `GET /api/v1/roadmaps`, `GET /api/v1/dashboard`).
