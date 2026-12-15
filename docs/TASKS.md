# Current milestone: V1.5.0 – Adaptive Learning Intelligence & Dynamic Resource Discovery (Release Candidate Ready)
Status: **Implemented & Verified Locally on `release/v1.5.0`** — awaiting project-owner review before production release.

- [x] Additive Flyway migration `V18__adaptive_learning_intelligence.sql` (`discovered_resources`, `discovered_resource_concepts`, `adaptive_strategy_history`, `learning_sessions`, `resource_feedback`, `provider_quota_usage`) verified on PG16 (`V12 -> V18`).
- [x] `com.evolvia.backend.adaptive` (`ADAPTIVE_STRATEGY_V1`, `RESOURCE_RANK_V1`, `UrlSafetyValidator`, `ProviderQuotaService`, 5 `ResourceDiscoveryProvider` adapters, `LearningPromptService` V1.5 overload, auto-linked session-to-reassessment outcomes, `APP_ADAPTIVE_LEARNING_ENABLED` gate) — **103/103** backend tests passing.
- [x] Frontend `V1.5` integration (`CompetencyDashboardPage`, `RoadmapDetailPage` / `RoadmapItemCard`, `AssessmentResultsPage` strategy adaptation, `SkillDetailPage` resources, `V1.5` footer) — **23/23** frontend tests, `0` lint/audit issues, `./scripts/run-acceptance.sh` **7/7** passing (`14.5 s`).
- [x] 512 MiB Docker benchmark (`p95 = 36.83 ms`, cgroup peak `338.27 MiB / 512 MiB`, `OOMKilled=false`) & `v1.4.0` rollback compatibility verified.

## Completed milestones
- `v0.1.0`–`v1.4.0`: Foundation, JWT auth & profile, 160-MCQ granular assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, Skill → Topic → Subtopic taxonomy + prerequisite DAG, Longitudinal Mastery Tracking + Automated Release Acceptance, and Targeted Reassessment + Individual Weakness Detection (`rollback/v1.3.1-compat` emergency artifact `48ab961` verified).

## Next milestone
V1.5.0 Controlled Production Release (do not merge `master` or deploy without explicit approval).
