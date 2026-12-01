# Current milestone: V1.1 – Scalable Skill, Topic, Subtopic & Prerequisite Taxonomy
Status: **Implemented locally (pending user review, approval, production migration, and `v1.1.0` tag)**.

- [x] Additive Flyway migrations `V7`–`V9` (`skill_topics`, `skill_subtopics`, `concept_prerequisites`, composite FK mappings on `questions` & `learning_resources`, 40 topics, 120 subtopics, 39 prerequisite edges, 18 focused + 14 broad resources, 60 mapped questions).
- [x] `com.evolvia.backend.taxonomy` module (`PrerequisiteGraphService` DFS + Kahn topological sort, `TaxonomyService`, `TaxonomyController` read-only endpoints).
- [x] Testcontainers PostgreSQL 16 verification (`TaxonomyMigrationAndIntegrityTest`: fresh `V0_1`–`V9`, `ddl-auto: validate`, DB constraint rejections, and `V0_1`–`V6` → `V9` upgrade preserving student data) + `PrerequisiteGraphServiceTest` + `TaxonomyControllerTest` (**66/66** backend tests passing).
- [x] Frontend Skill Explorer (`/skills`, `/skills/:skillId`) with honest `UNKNOWN` topic mastery, `REQUIRED` vs `RECOMMENDED` prerequisite badges, and accessible accordions (`4/4` tests, `0` lint warnings/errors, clean Vite build).
- [ ] User review & approval, production Neon migration, deployment, and `v1.1.0` tag.

## Completed milestones
- `v0.1.0`–`v0.9.0`, `v1.0.0`: Foundation, JWT auth & profile, 60-MCQ assessments, career intelligence & skill gaps, personalized learning roadmaps, integrated dashboard, HttpOnly refresh rotation, layered rate limiting, and INR 0 cloud deployment.

## Next milestone
V1.2+ — awaiting user instructions (do not start without explicit approval).
