# Changelog

## [Unreleased]
### Added (V0.3 – Skill Assessment Engine)
- Flyway migrations `V2__assessment_schema.sql` and `V3__question_bank.sql`:
  - Domain catalogue: 3 career roles (`Full Stack Developer`, `AI/ML Engineer`, `Data Analyst`), 10 skills, `role_skills` weight matrix, and 60 curated MCQs (6 per skill; 20 EASY, 20 MEDIUM, 20 HARD) with explanations.
  - Assessment tables: `assessment_attempts`, `assessment_answers`, `student_skill_scores`.
- Backend (`com.evolvia.backend.career`, `com.evolvia.backend.assessment`):
  - `GET /api/v1/careers` returning roles, skill weights, and question counts.
  - `POST /api/v1/assessments/start`, `GET /api/v1/assessments/{attemptId}`, `POST /api/v1/assessments/submit` (pessimistic write lock, deterministic scoring, unanswered = 0), `GET /api/v1/assessments/{attemptId}/results`, and `GET /api/v1/assessments` (history).
- Frontend:
  - `AssessmentsPage` (track selection, instructions, history), `AssessmentRunnerPage` (MCQ runner, navigator, progress bar, confirmation modal), `AssessmentResultsPage` (Recharts skill-wise bar chart + question review with explanations), and updated `DashboardPage`.
- Automated tests: 23 backend tests passing (`BackendApplicationTests`, `SecurityConfigTest`, `AuthControllerTest`, `ProfileControllerTest`, `AssessmentControllerTest`) and clean frontend `oxlint` + `vite build`.

## [0.2.0] - 2026-11-29
### Added (V0.2 – Authentication & Student Profiling)
- `V1__schema.sql`, BCrypt + HS256 JWT auth, `STUDENT`-only registration, student profile API, and React SaaS UI.

## [0.1.0] - 2026-11-29
### Added (V0.1 – Project Foundation)
- Root `.gitignore`, `.env.example`, Spring Boot 3.4.13 / Java 21, PostgreSQL 16 + Flyway baseline, Security + CORS, and health UI.
