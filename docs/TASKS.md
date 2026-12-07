# Current milestone: V1.3.0 – Individual Mastery Tracking & CI/CD Enhancement (Local Implementation Complete)
Status: **Implemented & Verified Locally on `release/v1.3.0`** — awaiting project-owner review before production release (not merged into `master`, not tagged `v1.3.0`).

- [x] Additive Flyway migration `V13__longitudinal_competency_schema.sql` (`student_competency_profiles`, `student_competency_events`, `competency_processing_log`) verified on PostgreSQL 16 (`V0_1`–`V13` fresh and `V12 -> V13` upgrade).
- [x] `com.evolvia.backend.competency` module (`MasteryEstimationEngine`, `CompetencyEvidenceService`, `CompetencyBackfillService`, `CompetencyQueryService`, `CompetencyController` `/api/v1/competencies/**`) — **86/86** backend tests passing.
- [x] Frontend Competency Dashboard (`/competencies`, `Mastery` nav link, `V1.3` footer, Dashboard/Skill Explorer integration) — **18/18** frontend tests, `0` lint warnings/errors, `0` critical runtime audit vulnerabilities, clean Vite build.
- [x] Enhanced CI/CD pipeline (`.github/workflows/ci.yml`, `docs/CICD.md`), 512 MiB Docker verification (**339.1 MiB** idle, **367.7 MiB** post-workload, `OOMKilled=false`, `RestartCount=0`), and Playwright E2E verified.

## Completed milestones
- `v0.1.0`–`v1.2.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, and Skill → Topic → Subtopic taxonomy + prerequisite DAG.

## Next milestone
V1.3.0 production release (upon project-owner approval) / V1.4 Targeted Reassessment (do not start without explicit approval).
