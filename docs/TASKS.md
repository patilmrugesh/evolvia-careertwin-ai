# Current milestone: V1.3.0 – Individual Mastery Tracking, Unified Assessment Experience & Automated Acceptance (Officially Released)
Status: **Released (`v1.3.0`)** — deployed on Render (`1.3.0`) + Cloudflare Pages + Neon PostgreSQL 16 (`V15`).

- [x] Additive Flyway migrations `V13__longitudinal_competency_schema.sql`, `V14__competency_versioning_and_backfill_hardening.sql`, and `V15__competency_atomic_activation.sql` verified on PostgreSQL 16 (`V0_1`–`V15` fresh, `V12 -> V15` upgrade, and V1.2 rollback compatibility).
- [x] `com.evolvia.backend.competency` module (`MasteryEstimationEngine`, `CompetencyEvidenceService`, `CompetencyBackfillService`, `CompetencyQueryService`, `CompetencyController` `/api/v1/competencies/**`) — **90/90** backend tests passing.
- [x] Frontend Competency Dashboard (`/competencies`, `Mastery` nav link, `V1.3` footer, unified assessment scope configuration) — **20/20** frontend tests, `0` lint warnings/errors, `0` critical runtime audit vulnerabilities, clean Vite build.
- [x] Automated Release Acceptance Suite (`./scripts/run-acceptance.sh` **5/5** passing, live production smoke **3/3** passing, CI [`47867057780`](https://github.com/patilmrugesh/evolvia-careertwin-ai/actions/runs/47867057780) green), 512 MiB Docker workload benchmark (**308.7 MiB** idle, **358.8 MiB** post-workload, **393.69 MiB** peak, `OOMKilled=false`, `RestartCount=0`).

## Completed milestones
- `v0.1.0`–`v1.3.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, Skill → Topic → Subtopic taxonomy + prerequisite DAG, and Longitudinal Mastery Tracking + Automated Release Acceptance.

## Next milestone
V1.4 Targeted Reassessment (do not start without explicit approval).
