# Current milestone: V1.2.0 – Official Release Complete
Status: **Released (`v1.2.0`)** — `release/v1.2.0` merged into `master`, Flyway `V10`–`V12` verified on Neon, Render & Cloudflare Pages deployed (`1.2.0` / `V1.2`), live smoke tests, 19/19 local UAT, and 11/11 production UAT passed, `v1.2.0` tag and GitHub Release published.

- [x] Additive Flyway migrations `V10`–`V12` (question versioning/immutability trigger including `SUPERSEDED`/`ARCHIVED`, composite FK on `assessment_answers`, authoritative scope XOR + legacy `v1.1` trigger on `assessment_attempts`, `student_topic_scores`, `student_subtopic_scores`, `student_skill_scores.evidence_status`, and `60` → `160` curated MCQs across all `40` topics).
- [x] Backend granular assessment engine (`QuestionSelectionEngine`, `GranularScoringService`, `AssessmentEvidenceProperties`, `CompetencyResolutionService` broad-evidence isolation, `GET /api/v1/assessments/coverage`, `ActuatorInfoConfig`, `scripts/dev-backend.sh` stale-port guard) — **76/76** backend tests passing.
- [x] Rollback compatibility verified (`evolvia-backend:v1.1-local` with normal Flyway validation against `V12`-migrated PostgreSQL 16).
- [x] Frontend granular assessment UI (`AssessmentsPage` scope tabs + `By Subtopic` + coverage preview, `AssessmentRunnerPage` coverage notice, `AssessmentResultsPage` evidence badges + topic/subtopic breakdowns, `SkillDetailPage` deep-links, `AppShell` `V1.2` footer) — **15/15** frontend tests, `0` lint warnings/errors, clean Vite build.
- [x] 512 MB Docker memory (**302.2 MiB** idle, **318.2 MiB** post-workload, `OOMKilled=false`, `RestartCount=0`) & Playwright E2E on `http://localhost:5173` verified.

## Completed milestones
- `v0.1.0`–`v1.0.0`, `v1.1.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, and Skill → Topic → Subtopic taxonomy + prerequisite DAG.

## Next milestone
V1.3 — Individual Mastery Tracking (do not start without explicit approval).
