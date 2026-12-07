# Current milestone: V1.3.0 – Individual Mastery Tracking & CI/CD Enhancement (Local Implementation Complete)
Status: **Implemented & Verified Locally on `release/v1.3.0`** — awaiting project-owner review before production release (not merged into `master`, not tagged `v1.3.0`).

- [x] Additive Flyway migrations `V13__longitudinal_competency_schema.sql`, `V14__competency_versioning_and_backfill_hardening.sql`, and `V15__competency_atomic_activation.sql` verified on PostgreSQL 16 (`V0_1`–`V15` fresh, `V12 -> V15` upgrade, and V1.2 rollback compatibility).
- [x] `com.evolvia.backend.competency` module (`MasteryEstimationEngine`, `CompetencyEvidenceService`, `CompetencyBackfillService`, `CompetencyQueryService`, `CompetencyController` `/api/v1/competencies/**`) — **90/90** backend tests passing.
- [x] Frontend Competency Dashboard (`/competencies`, `Mastery` nav link, `V1.3` footer, unified assessment scope configuration) — **20/20** frontend tests, `0` lint warnings/errors, `0` critical runtime audit vulnerabilities, clean Vite build.
- [x] Automated Release Acceptance Suite (`./scripts/run-acceptance.sh`, `frontend/e2e/release-acceptance.spec.ts` **5/5** passing, CI `@smoke` gate + manual `.github/workflows/acceptance.yml`), 512 MiB Docker workload benchmark (**312.3 MiB** idle, **358.9 MiB** post-workload across `0/10/100/500` assessments, `OOMKilled=false`, `RestartCount=0`).

## Completed milestones
- `v0.1.0`–`v1.2.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, and Skill → Topic → Subtopic taxonomy + prerequisite DAG.

## Next milestone
V1.3.0 production release (upon project-owner approval) / V1.4 Targeted Reassessment (do not start without explicit approval).
