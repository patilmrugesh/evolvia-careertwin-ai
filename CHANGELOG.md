# Changelog

## [0.4.0] - 2026-11-30
### Added (V0.4 – Career Recommendation & Skill-Gap Intelligence Engine)
- Competency resolution (`CompetencyResolutionService`, `ResolvedSkillCompetency`, `EvidenceStatus`):
  - Single-query `JOIN FETCH` resolution of latest validated skill scores across `SUBMITTED` attempts (`submittedAt DESC, attempt.id DESC`), ignoring `STARTED` attempts and self-reported profile skills.
  - Explicit separation of unassessed (`UNKNOWN`) skills from measured `0.00` scores.
- Skill-gap & matching engine (`com.evolvia.backend.skillgap`, `com.evolvia.backend.career`):
  - `GET /api/v1/recommendations` returning all 3 career roles with `measuredMatch`, `assessmentCoverage`, `coverageAdjustedScore`, 60% minimum coverage heuristic (`SUFFICIENT_EVIDENCE` vs `INSUFFICIENT_EVIDENCE`), deterministic ranking, separate `interestAligned`, strengths, improvement areas, unassessed skills, and explainable summaries.
  - `GET /api/v1/skill-gaps/{roleId}` returning prioritized measured gaps (`NEEDS_IMPROVEMENT`), assessment-first `UNKNOWN` skills (`null` gap/priority), `REQUIREMENT_MET` strengths, and source assessment provenance (`sourceAttemptId`, `assessedAt`).
- Frontend Career Intelligence UI:
  - `CareerIntelligencePage` (`/careers`) with Recharts comparison chart, role match cards, coverage progress bars, and insufficient-evidence empty states.
  - `SkillGapDetailPage` (`/careers/:roleId/gaps`) with Recharts current-vs-required proficiency chart, prioritized gaps, unassessed skill callouts, and source assessment links.
- Automated tests: 34 backend tests passing (`SkillGapServiceUnitTest`: 4, `CareerIntelligenceControllerTest`: 5, plus 25 V0.1–V0.3 regression tests), clean frontend `oxlint` + `vite build`, and full Playwright Chrome E2E verification across 2 distinct student profiles and mobile responsive layout.

## [0.3.0] - 2026-11-30
### Added (V0.3 – Skill Assessment Engine)
- Flyway `V2__assessment_schema.sql` and `V3__question_bank.sql` (3 roles, 10 skills, 60 MCQs), server-graded assessment engine, and Recharts results/history UI.

## [0.2.0] - 2026-11-29
### Added (V0.2 – Authentication & Student Profiling)
- `V1__schema.sql`, BCrypt + HS256 JWT auth, `STUDENT`-only registration, student profile API, and React SaaS UI.

## [0.1.0] - 2026-11-29
### Added (V0.1 – Project Foundation)
- Root `.gitignore`, `.env.example`, Spring Boot 3.4.13 / Java 21, PostgreSQL 16 + Flyway baseline, Security + CORS, and health UI.
