# Current milestone: V1.1.0 – Official Release Complete
Status: **Released (`v1.1.0`)** — `release/v1.1.0` merged into `master`, Flyway `V7`–`V9` live on Neon, Render & Cloudflare Pages deployed, live smoke tests and user UAT passed, `v1.1.0` tag and GitHub Release published.

- [x] Additive Flyway migrations `V7`–`V9` (`skill_topics`, `skill_subtopics`, `concept_prerequisites`, composite FK mappings on `questions` & `learning_resources`, 40 topics, 120 subtopics, 39 prerequisite edges, 18 focused + 14 broad resources, 60 mapped questions).
- [x] `com.evolvia.backend.taxonomy` module (`PrerequisiteGraphService` DFS + Kahn topological sort, `TaxonomyService`, `TaxonomyController` read-only endpoints).
- [x] Testcontainers PostgreSQL 16 verification (`TaxonomyMigrationAndIntegrityTest`) + `PrerequisiteGraphServiceTest` + `TaxonomyControllerTest` (**66/66** backend tests passing).
- [x] Frontend Skill Explorer (`/skills`, `/skills/:skillId`) with honest `UNKNOWN` topic mastery, `REQUIRED` vs `RECOMMENDED` prerequisite badges, accessible accordions, V1.0 `404` fallback, and `V1.1` footer (`11/11` tests, `0` lint warnings/errors, clean Vite build).
- [x] Production deployment (`0a02709`), live taxonomy counts (`10`/`40`/`120`/`60`/`32`), Playwright production smoke test, user UAT approval, and user-approved Neon backup waiver for V1.1.0 documented.
- [x] Final documentation updated, `v1.1.0` annotated tag pushed, and GitHub Release `Evolvia – CareerTwin AI V1.1.0` created.

## Completed milestones
- `v0.1.0`–`v1.0.0`, `v1.1.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, INR 0 cloud deployment, and Skill → Topic → Subtopic taxonomy + prerequisite DAG.

## Next milestone
V1.2+ — awaiting user instructions (do not start without explicit approval).
