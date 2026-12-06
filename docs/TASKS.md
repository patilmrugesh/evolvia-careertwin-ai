# Current milestone: V1.2.0 – Granular Assessment Engine (Local Implementation Complete)
Status: **Implemented & Verified Locally on `release/v1.2.0`** — awaiting user review before production release (not merged into `master`, not tagged `v1.2.0`).

- [x] Additive Flyway migrations `V10`–`V11` (question versioning/immutability trigger, composite FK on `assessment_answers`, authoritative scope XOR on `assessment_attempts`, `student_topic_scores`, `student_subtopic_scores`, `student_skill_scores.evidence_status`, and `60` → `160` curated MCQs across all `40` topics).
- [x] Backend granular assessment engine (`QuestionSelectionEngine`, `GranularScoringService`, `AssessmentEvidenceProperties`, `CompetencyResolutionService` broad-evidence isolation, `GET /api/v1/assessments/coverage`, `ActuatorInfoConfig`, `scripts/dev-backend.sh` stale-port guard) — **74/74** backend tests passing.
- [x] Rollback compatibility verified (`evolvia-backend:v1.1-local` against `V11`-migrated PostgreSQL 16).
- [x] Frontend granular assessment UI (`AssessmentsPage` scope tabs + coverage preview, `AssessmentRunnerPage` coverage notice, `AssessmentResultsPage` evidence badges + topic/subtopic breakdowns, `SkillDetailPage` deep-links) — **15/15** frontend tests, `0` lint warnings/errors, clean Vite build.
- [x] 512 MB Docker memory (**304.9 MiB** idle, **334.6 MiB** post-workload) & Playwright E2E verified.

## Completed milestones
- `v0.1.0`–`v1.0.0`, `v1.1.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, and Skill → Topic → Subtopic taxonomy + prerequisite DAG.

## Next milestone
V1.2.0 production release (upon user approval) / V1.3+ (do not start without explicit approval).
