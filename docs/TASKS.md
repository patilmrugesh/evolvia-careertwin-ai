# Current milestone: V0.5 – personalized learning roadmap & integrated dashboard
Status: **Implemented and verified; awaiting release approval**.

- [x] Phase A: Validate `v0.4.0`, run regression suite (34/34 backend, lint + build frontend), update SRS/ROADMAP/ARCHITECTURE with Career Digital Twin vision.
- [x] Phase B–H: Flyway `V4__roadmap_schema.sql` & `V5__learning_resource_catalogue.sql` (all 10 skills, 32 curated resources, partial unique active index, revisions).
- [x] Phase C–I: Implement `roadmap` (`LearningResource`, `Roadmap`, `RoadmapItem`, `RoadmapRevision`, `LearningPromptService`, `RoadmapService`, `RoadmapController`) and `dashboard` (`DashboardService`, `DashboardController`).
- [x] Phase J–K: Build frontend `RoadmapPage`, `RoadmapDetailPage`, `RoadmapHistoryPage`, updated `DashboardPage`, `RoadmapItemCard`, `LearningPromptCard`, and `AppShell` nav.
- [x] Phase L–M: Write and run unit & integration tests (40/40 backend passing), frontend `oxlint` + `vite build`, and 2-student Playwright Chrome E2E verification.
- [x] Phase N–O: Update all 9 documentation files and prepare completion report for approval before committing/tagging `v0.5.0`.

## Completed milestones
- `v0.1.0`: Foundation, Docker PostgreSQL 16, Flyway baseline, Security + CORS, Health UI.
- `v0.2.0`: JWT auth (`STUDENT` role), BCrypt, student profile CRUD, onboarding & dashboard UI.
- `v0.3.0`: Flyway `V2`+`V3` (3 roles, 10 skills, 60 MCQs), server-graded assessment engine, Recharts results & history.
- `v0.4.0`: Career recommendation & skill-gap intelligence engine (`CompetencyResolutionService`, `SkillGapService`, `CareerRecommendationService`, Recharts comparison/gap charts).

## Next milestone
V0.9 integration & deployment hardening.
