# Current milestone: V0.3 – skill assessment engine
Status: **Implemented and verified** (awaiting review before commit and tag `v0.3.0`).

- [x] Validate V0.2 (`v0.2.0`) and run V0.1/V0.2 regression suite (17/17 passing).
- [x] Create Flyway `V2__assessment_schema.sql` (`skills`, `career_roles`, `role_skills`, `questions`, `assessment_attempts`, `assessment_answers`, `student_skill_scores`).
- [x] Seed curated initial question bank in `V3__question_bank.sql`: 3 career roles, 10 skills, 60 MCQs (20 EASY, 20 MEDIUM, 20 HARD) with options, correct keys, and explanations.
- [x] Implement `CareerController` (`GET /api/v1/careers`) and `AssessmentController` (`POST /start`, `GET /{attemptId}`, `POST /submit`, `GET /{attemptId}/results`, `GET /assessments`).
- [x] Enforce profile prerequisite (`409`), ownership (`404`), pessimistic write locking on submit (`409` duplicate prevention), deterministic scoring (`100 * correct / total`), and zero pre-submission key leakage.
- [x] Build frontend assessment pages (`AssessmentsPage`, `AssessmentRunnerPage`, `AssessmentResultsPage` with Recharts bar chart) and update `DashboardPage` with latest validated skill scores.
- [x] Run backend tests (`./mvnw verify` — 23/23 passing), frontend `oxlint` + `vite build`, and live PostgreSQL E2E verification.

## Completed milestones
- `v0.1.0`: Foundation, Docker PostgreSQL 16, Flyway baseline, Security + CORS, Health UI.
- `v0.2.0`: JWT auth (`STUDENT` role), BCrypt, student profile CRUD, onboarding & dashboard UI.

## Known limitations
- Initial 60-MCQ bank is a curated MVP dataset, not an industry-validated psychometric exam.
- No automated Playwright browser click-through was executed in this session (verified via TypeScript/oxlint/build + live PostgreSQL API E2E).

## Next milestone
V0.4 career recommendation and skill-gap analysis (`GET /api/v1/recommendations`, `GET /api/v1/skill-gaps/{roleId}`).
