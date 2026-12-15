# Current milestone: V1.4.0 – Targeted Reassessment & Weakness Detection (Released)
Status: **Released (`v1.4.0`)** — deployed to Render (`1.4.0`), Cloudflare Pages (`V1.4`), and Neon PostgreSQL 16 (`V17`).

- [x] $O(N \log N)$ single-pass historical reconstruction (`MasteryEstimationEngine.computeAllWithCheckpoints`, `614/614` backfill in `5.99 s` / `362.21 MiB` peak; single-user `500`-assessment/`5,000`-answer reconstruction in `5.07 s` including restart / `373.9 MiB` under `512 MiB`).
- [x] Additive Flyway migrations `V16`–`V17` (`reassessment_plans`, `reassessment_plan_targets`, `TARGETED_REASSESSMENT` `VARCHAR(32)` scope, `160` `PUBLISHED` + `240` `DRAFT` = `400` total questions) verified on PostgreSQL 16.
- [x] `com.evolvia.backend.diagnostic` (`WEAKNESS_V1`, `REASSESSMENT_V1`, `TargetedOutcomeDto` before/after outcomes, `ConceptPrerequisite` DAG integration in `RoadmapService`, `app.reassessment.enabled` gate) — **93/93** backend tests passing.
- [x] 240-draft question bank audit (`0` structural failures, `docs/question-review/v14-draft-review.html`) + V1.3 rollback & V1.4 recovery verification.
- [x] Frontend `V1.4` integration (`Priority Weaknesses & Next Actions`, `Targeted` tab, `Targeted Reassessment Outcome` before/after card, `Verify via Targeted Reassessment` roadmap CTA, `SkillDetailPage` longitudinal badge) — **22/22** frontend tests, `0` lint/audit issues, `./scripts/run-acceptance.sh` **6/6** passing (`12.9 s`).

## Completed milestones
- `v0.1.0`–`v1.4.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, Skill → Topic → Subtopic taxonomy + prerequisite DAG, Longitudinal Mastery Tracking + Automated Release Acceptance, and Targeted Reassessment + Individual Weakness Detection (`rollback/v1.3.1-compat` emergency artifact `48ab961` verified).

## Next milestone
V1.5 Adaptive Learning Strategy (do not start without explicit approval).
