# Current milestone: V1.4.0 – Targeted Reassessment & Weakness Detection (Local Candidate Ready)
Status: **Implemented & Verified Locally on `release/v1.4.0`** — awaiting project-owner review & question-bank draft review before production release.

- [x] $O(N \log N)$ single-pass historical reconstruction (`MasteryEstimationEngine.computeAllWithCheckpoints`, `614/614` backfill in `5.99 s`, peak `362.21 MiB` under `512 MiB`).
- [x] Additive Flyway migrations `V16`–`V17` (`reassessment_plans`, `reassessment_plan_targets`, `TARGETED_REASSESSMENT` scope, `160` `PUBLISHED` + `240` `DRAFT` = `400` total questions) verified on PostgreSQL 16.
- [x] `com.evolvia.backend.diagnostic` (`WEAKNESS_V1`, `REASSESSMENT_V1`, `/api/v1/diagnostics/weaknesses`, `/api/v1/reassessments/**`) — **92/92** backend tests passing.
- [x] Frontend `V1.4` integration (`Priority Weaknesses & Next Actions` on `/competencies`, `Targeted` tab on `/assessments`), **20/20** frontend tests, `0` lint warnings/errors, `./scripts/run-acceptance.sh` **5/5** passing.

## Completed milestones
- `v0.1.0`–`v1.3.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, Skill → Topic → Subtopic taxonomy + prerequisite DAG, and Longitudinal Mastery Tracking + Automated Release Acceptance.

## Next milestone
V1.4 Targeted Reassessment (do not start without explicit approval).
