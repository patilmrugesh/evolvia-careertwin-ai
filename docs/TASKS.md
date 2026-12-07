# Current milestone: V1.3.0 – Individual Mastery Tracking & CI/CD Enhancement (Local Implementation Complete)
Status: **Implemented & Verified Locally on `release/v1.3.0`** — awaiting project-owner review before production release (not merged into `master`, not tagged `v1.3.0`).

- [x] Additive Flyway migrations `V13__longitudinal_competency_schema.sql` and `V14__competency_versioning_and_backfill_hardening.sql` verified on PostgreSQL 16 (`V0_1`–`V14` fresh, `V12 -> V14` upgrade, and V1.2 rollback compatibility).
- [x] `com.evolvia.backend.competency` module (`MasteryEstimationEngine`, `CompetencyEvidenceService`, `CompetencyBackfillService`, `CompetencyQueryService`, `CompetencyController` `/api/v1/competencies/**`) — **90/90** backend tests passing.
- [x] Frontend Competency Dashboard (`/competencies`, `Mastery` nav link, `V1.3` footer, Dashboard/Skill Explorer integration) — **18/18** frontend tests, `0` lint warnings/errors, `0` critical runtime audit vulnerabilities, clean Vite build.
- [x] Enhanced CI/CD pipeline (`.github/workflows/ci.yml`, `docs/CICD.md`), 512 MiB Docker workload benchmark (**312.3 MiB** idle, **358.9 MiB** post-workload across `0/10/100/500` assessments, `OOMKilled=false`, `RestartCount=0`), and Playwright E2E on `localhost:5173` verified.

## Completed milestones
- `v0.1.0`–`v1.2.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, and Skill → Topic → Subtopic taxonomy + prerequisite DAG.

## Next milestone
V1.3.0 production release (upon project-owner approval) / V1.4 Targeted Reassessment (do not start without explicit approval).
