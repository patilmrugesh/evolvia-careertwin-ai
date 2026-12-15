# Changelog

## [1.5.0] - 2026-12-15
### Released (V1.5.0 – Adaptive Learning Intelligence & Dynamic Resource Discovery)
- **Additive Flyway Migration (`V18`)**:
  - `V18__adaptive_learning_intelligence.sql`: Added `discovered_resources` (canonical URL SHA-256 deduplication, `metadata_verified` flag, `attribution_text`), `discovered_resource_concepts` (many-to-many with strict concept XOR), `adaptive_strategy_history` (idempotent cycle tracking via `uq_ash_reassessment_plan`), `learning_sessions` (`PLANNED`/`IN_PROGRESS`/`COMPLETED`/`SKIPPED`, `client_request_id` idempotency, before/after proficiency snapshots), `resource_feedback` (`HELPFUL`/`NOT_HELPFUL`/`TOO_EASY`/`TOO_HARD`, revisable), and `provider_quota_usage`.
- **Adaptive Strategy & Resource Discovery (`com.evolvia.backend.adaptive`)**:
  - `AdaptiveStrategyEngine` (`ADAPTIVE_STRATEGY_V1`): 9 strategies (`PREREQUISITE_REVISION`, `MISCONCEPTION_FOCUSED`, `FOUNDATIONAL_CONCEPT`, `WORKED_EXAMPLES`, `VISUAL_EXPLANATIONS`, `GUIDED_PRACTICE`, `INTERACTIVE_EXERCISES`, `PROJECT_BASED`, `ADVANCED_PROBLEM_SOLVING`), eligibility-before-ranking, combined boost cap (`<= 25`), modality rotation after stalled comparable cycles, and 3-cycle `CONSOLIDATION_BREAK` loop prevention.
  - `ResourceDiscoveryProvider` SPI & `UrlSafetyValidator`: `CuratedCatalogueProvider` (always-on fallback), `MdnIndexProvider` (`search-index.json`, 24h cached), optional `YouTubeDiscoveryProvider` (`YOUTUBE_API_KEY`, 100-unit search reservation), `StackExchangeProvider` (disabled without `STACKEXCHANGE_KEY`), and optional `GitHubRepoProvider` (`GITHUB_TOKEN`). Protected by HTTPS domain allowlist, private/loopback IP SSRF checks, `Redirect.NEVER`, 2.5s total discovery deadline, circuit breakers, and atomic `ProviderQuotaService` reservations.
  - `ResourceRankingService` (`RESOURCE_RANK_V1`): Non-negative exposure penalty, `NOT_HELPFUL` exclusion filter, canonical URL deduplication, and explicit `VERIFIED`/`ESTIMATED`/`UNAVAILABLE` metadata distinction.
  - `LearningPromptService.buildAdaptivePrompt`: Strategy-aware, misconception-aware, time-bounded external AI tutor prompts with zero PII and zero answer keys.
  - `AdaptiveLearningController`: `/api/v1/adaptive/recommendations`, `/api/v1/adaptive/skills/{skillId}/resources`, `/api/v1/learning-sessions/**`, `/api/v1/resources/feedback`, `/api/v1/adaptive/sessions/{sessionId}/tutor-prompt`, gated by `APP_ADAPTIVE_LEARNING_ENABLED`.
- **Frontend (`V1.5`)**: Integrated Adaptive Learning Plan & Ranked Resources, Learning Sessions (including auto-linked session-to-reassessment & `Verify via Reassessment`), Feedback, and External AI Tutor Prompt into `CompetencyDashboardPage`, `RoadmapDetailPage` / `RoadmapItemCard` (adaptive strategy, alternative resources, feedback), `AssessmentResultsPage` (`previousStrategy -> updatedStrategy` & adaptation explanation), and `SkillDetailPage`; updated footer to `V1.5`.
- **Verification**:
  - Backend: **104/104** tests passing (`./mvnw clean verify -Dspring.profiles.active=test -B`, including PG16 `V12 -> V18` upgrade, `AdaptiveStrategyAndRankingTest`, `AdaptiveLearningControllerTest`, and `AdaptiveExternalDiscoveryTest`).
  - Frontend: **23/23** unit tests passing, `oxlint` **0 warnings/errors**, `npm audit --omit=dev --audit-level=critical` **0 vulnerabilities**, clean Vite build.
  - Playwright Acceptance (`./scripts/run-acceptance.sh`): **7/7** passing (`14.5 s`, including full adaptive loop through targeted reassessment & strategy adaptation).
  - 512 MiB Docker Benchmark: Cached recommendations `p95 = 36.83 ms` (`avg = 23.66 ms`), 8 concurrent requests OK, session create `11.10 ms`, session complete `10.53 ms`, cgroup peak **`338.27 MiB / 512 MiB`** (`OOMKilled=false`, `RestartCount=0`).
  - V1.4 Rollback Compatibility & Feature Gate: Verified `v1.4.0` against `V18` DB with populated V1.5 sessions (`200` on auth/competencies/recommendations/assessments, `201` on roadmap, `V1.5` recovery `409` gated including indirect reassessment hook & `1` session preserved).
  - Production Backup & Controlled Release: Neon branch `v1-5-pre-release-backup` (no expiration), SHA-256 verified PG16 dump + isolated `V18` restore (`42` users, `27` attempts, `160` published questions, `240` inactive drafts, `32` curated resources, `6` new `V18` tables), backend-first Render deploy (`1.5.0`, `APP_ADAPTIVE_LEARNING_ENABLED=false` -> `409` verified), Cloudflare Pages `V1.5` deploy, `APP_ADAPTIVE_LEARNING_ENABLED=true` activation, and 13-step live Playwright adaptive-learning production smoke test (`0` page errors, `0` HTTP 5xx). External resource providers remain disabled in production by default.

## [1.4.0] - 2026-12-15
### Released (V1.4.0 – Targeted Reassessment, Weakness Detection & O(N log N) Backfill)
- **Additive Flyway Migrations (`V16`–`V17`)**:
  - `V16__weakness_detection_and_reassessment.sql`: Added `reassessment_plans`, `reassessment_plan_targets`, `assessment_attempts.reassessment_plan_id` (`ON DELETE RESTRICT`, `TARGETED_REASSESSMENT` scope XOR), and `AI_GENERATED_DRAFT` provenance support.
  - `V17__question_bank_v14_expansion_drafts.sql`: Expanded the catalogue from `160` to **400** items by adding **240** `DRAFT` (`AI_GENERATED_DRAFT`, `active = false`) questions prioritizing the `6` uncovered and `72` single-question subtopics (`160 PUBLISHED + 240 DRAFT = 400` across `400` distinct groups; `0` subtopics with `< 3` groups).
- **Diagnostic & Reassessment Engine (`com.evolvia.backend.diagnostic`)**:
  - `WeaknessDetectionService` (`WEAKNESS_V1`): Mutually exclusive categories (`UNASSESSED`, `INSUFFICIENT_EVIDENCE`, `DEMONSTRATED_WEAKNESS`, `DECLINING_PERFORMANCE`, `INCONSISTENT_PERFORMANCE`, `MEETS_TARGET`, `STRONG_KNOWLEDGE`), `0.75` consistency threshold, parent-skill relevance inheritance, `>= 2`-group misconception evidence guardrail, and `QuestionInvalidation` exclusion.
  - `ReassessmentService` (`REASSESSMENT_V1`): Overlapping target consolidation, `ConceptPrerequisite` topological ordering, `UNSEEN`/`LOW_EXPOSURE`/`SATURATED` exclusion, `READY`/`LIMITED_FRESH_QUESTIONS`/`BLOCKED_NO_FRESH_QUESTIONS` revalidation, pessimistic concurrency locks, `app.reassessment.enabled` feature gate, and before/after proficiency recording (`TargetedOutcomeDto` on `AssessmentResultResponse` with comparable improvement & stalled-progress detection).
  - `RoadmapService`: Replaced hardcoded `SKILL_PREREQUISITES` with `ConceptPrerequisiteRepository` taxonomy DAG edges while preserving `LATEST_ELIGIBLE` Career Match parity.
- **$O(N \log N)$ Historical Reconstruction (`MasteryEstimationEngine.computeAllWithCheckpoints`)**:
  - Replaced $O(A^2 \log A)$ prefix-history recomputation with single-pass checkpoints + batched `saveAll`; `614/614` synthetic backfill completed in **`5.99 s`** under `512 MiB` (`362.21 MiB` cgroup peak, `OOMKilled=false`); single-user `500`-assessment (`5,000`-answer) reconstruction completed in **`5.07 s`** (including container restart; `373.9 MiB / 512 MiB`, `OOMKilled=false`, `RestartCount=0`).
- **Question Bank Audit & Local Review Workbench**:
  - Audited all `240` `DRAFT` questions (`0` structural failures, `0` duplicate prompts) and generated self-contained local review UI (`docs/question-review/v14-draft-review.html`) + audit summary (`docs/question-review/v14-draft-audit-summary.json`); published-only baseline remains `160` (`6` uncovered, `72` single-question, `42` `>=2`-question subtopics).
- **Rollback Compatibility**:
  - Verified `evolvia-backend:v1.3-local` (`1.3.0`) against a `V17` DB with `TARGETED_REASSESSMENT` rows: `1.3.0` fails (`500`) on endpoints reading `AssessmentScopeType` (`competencies`, `recommendations`, `targeted_results`, `roadmap_gen`), while ordinary assessments succeed (`201`/`200`) and V1.4 recovers cleanly (`200`). Mitigation: `APP_REASSESSMENT_ENABLED=false` feature gate in V1.4 (verified `409` on plan creation/start) before any binary rollback.
- **Frontend & Verification (`V1.4`)**: Integrated Priority Weaknesses & Next Actions on `/competencies`, `Targeted` reassessment tab on `/assessments`, `Targeted Reassessment Outcome` before/after card on `/results`, `Verify via Targeted Reassessment` CTA on `RoadmapItemCard`, and longitudinal context on `SkillDetailPage`; **93/93** backend, **22/22** frontend, `0` lint/audit issues, **6/6** `./scripts/run-acceptance.sh` passing (`12.9 s`).
- **Production Verification (`v1.4.0`, CI [`49481030275`](https://github.com/patilmrugesh/evolvia-careertwin-ai/actions/runs/49481030275))**: Neon backup branch `v1-4-pre-release-backup` + local dump `evolvia-prod-pre-v14-20261215T063140Z.dump` (SHA-256 `OK`, isolated `V16`–`V17` restore `36` users, `25` attempts, `160` published + `240` draft questions, `751` active profiles); Render backend `1.4.0` `UP`; Cloudflare Pages `V1.4` live smoke passed (`409 REASSESSMENT_DISABLED` when gated, and full targeted reassessment `Before:`/`After:` outcome verified with `APP_REASSESSMENT_ENABLED=true`, `0` page errors, `0` HTTP `5xx`); emergency rollback artifact verified on `rollback/v1.3.1-compat` (`48ab961`).

## [1.3.0] - 2026-12-07
### Released (V1.3.0 – Individual Mastery Tracking, Unified Assessment Experience & Automated Release Acceptance)
- **Additive Flyway Migrations (`V13`–`V15`)**:
  - `V13__longitudinal_competency_schema.sql`: Added `student_competency_profiles` (`SKILL` | `TOPIC` | `SUBTOPIC` with strict XOR `chk_competency_profile_concept_xor` and partial unique indexes per granularity), `student_competency_events` (bounded per-attempt delta & structured JSONB explanation parameters), and `competency_processing_log`.
  - `V14__competency_versioning_and_backfill_hardening.sql`: Hardened algorithm-version co-existence with composite PK `(attempt_id, algorithm_version)` on `competency_processing_log`, `is_active` + version-scoped unique indexes on `student_competency_profiles`, `(attempt_id, profile_id, algorithm_version)` uniqueness on `student_competency_events`, `question_invalidations` table for excluding compromised items, and `idx_assessment_attempts_user_started_id` for chronological exposure ordering.
  - `V15__competency_atomic_activation.sql`: Added partial unique indexes (`uq_competency_profile_active_skill`, `uq_competency_profile_active_topic`, `uq_competency_profile_active_subtopic`) enforcing at most one active profile per `(user_id, concept)` across algorithm versions.
- **Longitudinal Competency Module (`com.evolvia.backend.competency`)**:
  - `MasteryEstimationEngine` (`EVOLVIA_LONGITUDINAL_V1`): Conservative exposure tracking across both `STARTED` and `SUBMITTED` attempts ordered by `(startedAt ASC, attemptId ASC, questionId ASC)`, grading only `SUBMITTED` attempts (`λ = 0.85`; `EASY=0.80`, `MEDIUM=1.00`, `HARD=1.25`; exposure saturation `1.00 -> 0.35 -> 0.15 -> 0.00` for `k >= 4` encounters). Separates independent evidence counts (`distinctQuestionGroups`, `effectiveQuestionCount`) from difficulty weights, enforces granularity-specific trend comparability (`SKILL >= 3` groups & `>= 2.40` weight, `TOPIC >= 2` & `>= 1.60`, `SUBTOPIC >= 1` & `>= 0.80`), and defers sample-stddev `consistencyScore` (`null`) until `>= 3` comparable attempts exist.
  - `CompetencyEvidenceService`, `CompetencyBackfillService`, & `CompetencyQueryService`: Synchronously updates longitudinal profiles inside `AssessmentService.submitAssessment` using user-level pessimistic locking (`findByIdForUpdate`) + version-aware `competency_processing_log` idempotency, with non-blocking async startup backfill (`25`-user chunks, `500`-row `AssignedObservationRow` projection, `O(A)` incremental rebuild, atomic version activation, and `reconstructionPending` visibility). Preserves existing V1.2 Career Match calculations (`app.competency.career-match-source=LATEST_ELIGIBLE`).
  - `CompetencyController`: Added `/api/v1/competencies/overview`, `/skills/{skillId}`, `/topics/{topicId}`, `/subtopics/{subtopicId}`, and paginated `/events`.
- **Frontend Mastery Dashboard & Unified Assessment Experience**:
  - Added `/competencies` (`Mastery` nav link in `AppShell.tsx` with `V1.3` footer), Recharts progression timeline, skill/topic/subtopic proficiency & band cards, trend badges, `reconstructionPending` banner, and deterministic explanation history, integrated with `DashboardPage` and `SkillDetailPage`.
  - Unified `AssessmentsPage.tsx` with `Skill`, `Topic`, `Subtopic`, and `Question Count` selectors across Mastery, Skill Explorer, and Assessments entry points (`resolveAssessmentSelectionFromSearchParams` / `buildAssessmentScopeParams`).
- **Automated Release Acceptance & CI/CD (`.github/workflows/ci.yml`, `.github/workflows/acceptance.yml`, `scripts/run-acceptance.sh`, `scripts/backup-and-rehearse.sh`)**:
  - Added single-command isolated Playwright release acceptance runner (`./scripts/run-acceptance.sh`, **5/5** passing), CI `@smoke` gate inside the 512 MiB Docker job, manual `workflow_dispatch` full acceptance workflow, and private-prompt Neon backup + isolated `V15` migration rehearsal script.
- **Verification**:
  - Backend: **90/90** tests passing (`./mvnw verify -Dspring.profiles.active=test -B`, including Testcontainers PG16 `V0_1`–`V15` fresh & `V12 -> V15` upgrade).
  - Frontend: **20/20** unit tests passing (`npm test`), `oxlint` **0 warnings, 0 errors**, `npm audit --omit=dev --audit-level=critical` **0 vulnerabilities**, clean `tsc -b && vite build`.
  - 512 MiB Docker Benchmark: `308.7 MiB / 512 MiB (60.29%)` idle, `358.8 MiB / 512 MiB (70.07%)` post-workload, `393.69 MiB / 512 MiB (76.9%)` cgroup peak (`OOMKilled=false`, `RestartCount=0`).
  - Production Verification (`v1.3.0`, CI [`47867057780`](https://github.com/patilmrugesh/evolvia-careertwin-ai/actions/runs/47867057780)): Neon backup `v1-3-pre-release-backup` + isolated restore (`16/16` migrations, `21/21` submitted attempts backfilled, `735` active profiles); Render backend `1.3.0` `UP`; Cloudflare Pages live smoke **3/3** passed (`46.1s`).

## [1.2.0] - 2026-12-07
### Released (V1.2.0 – Granular Assessment Engine & 160-MCQ Bank)
- **Additive Flyway Migrations (`V10`–`V12`)**:
  - `V10__granular_assessment_schema.sql`: Added question versioning & immutability (`question_group_id`, `version`, `provenance`, `review_status`, partial unique `uq_questions_group_published`, and PostgreSQL `prevent_published_question_mutation()` trigger); composite FK `(question_id, question_version)` on `assessment_answers`; single authoritative assessment scope (`scope_type`, `target_skill_id`, `target_topic_id`, `target_subtopic_id`, `requested_question_count`, `available_question_count`) with strict XOR `chk_assessment_attempts_scope_xor`; granular score tables `student_topic_scores` and `student_subtopic_scores`; and `student_skill_scores.evidence_status` (`MEASURED` | `INSUFFICIENT_EVIDENCE` | `UNKNOWN`).
  - `V11__question_bank_v12_expansion.sql`: Expanded curated MCQ bank from **60** to **160** published questions (**+100** questions; `4` questions per topic across all `40` topics; `53 EASY`, `67 MEDIUM`, `40 HARD`; `42` subtopics with `>= 2` questions, `72` with `1`, `6` uncovered).
  - `V12__question_immutability_and_quality_fixes.sql`: Hardened `prevent_published_question_mutation()` so `ARCHIVED` rows are also immutable and cannot be re-published, and added `normalize_legacy_assessment_attempt_scope()` `BEFORE INSERT` trigger so rolled-back `v1.1` `ROLE` attempts normalize `scope_type` cleanly under `chk_assessment_attempts_scope_xor`.
- **Backend Granular Assessment Engine (`com.evolvia.backend.assessment`)**:
  - `QuestionSelectionEngine`: Domain-independent `question_group_id`-based exposure intelligence (unseen groups prioritized first, then least-recently-exposed, no duplicate groups per attempt, deterministic topic round-robin and difficulty stratification).
  - `GranularScoringService` + `AssessmentEvidenceProperties`: Configurable evidence integrity thresholds (`skillMinQuestions = 5`, `skillMinTopicCoverageRatio = 0.50`, `skillMinDistinctDifficulties = 2`, `topicMinQuestions = 3`, `subtopicMinQuestions = 2`). `TOPIC` and `SUBTOPIC` quizzes never overwrite broad skill competency (`evidenceStatus = INSUFFICIENT_EVIDENCE`); `CompetencyResolutionService` filters strictly to broad `MEASURED` skills so Career Match cannot be gamed by narrow quizzes.
  - `AssessmentController` & `AssessmentService`: Added `GET /api/v1/assessments/coverage`, extended `POST /api/v1/assessments/start` with `scopeType`/`scopeId`/`questionCount` (rejecting conflicting `roleId` vs `scopeType`/`scopeId`), extended `/submit` and `/results` with `topicScores` and `subtopicScores`, and updated `TaxonomyService` to resolve latest topic/subtopic evidence.
  - Diagnostics & Local DX: Exposed non-sensitive `/actuator/info` (`app.name`, `app.version`, `management.info.env.enabled=false`) via `ActuatorInfoConfig`, and added `scripts/dev-backend.sh` stale-port guard (refuses to start if port `8080` is bound without auto-terminating).
- **Frontend Granular Assessment UX**:
  - Added scope selector tabs (`Career Track`, `By Skill`, `By Topic`, `By Subtopic`, `Comprehensive`) + live coverage preview + URL query preselection (`?scopeType=...&scopeId=...`) in `AssessmentsPage.tsx`, coverage notices in `AssessmentRunnerPage.tsx`, `MEASURED` vs `INSUFFICIENT EVIDENCE` badges + Topic/Subtopic breakdowns in `AssessmentResultsPage.tsx`, `"Assess Skill"` / `"Assess Topic"` / `"Assess Subtopic"` deep-links in `SkillDetailPage.tsx`, and `V1.2` footer in `AppShell.tsx`.
- **Verification**:
  - Backend: **76/76** tests passing (`./mvnw verify -Dspring.profiles.active=test`, including Testcontainers PostgreSQL 16 `V0_1`–`V12` and `V0_1`–`V6` → `V12` upgrade, `PUBLISHED` → `SUPERSEDED` → `ARCHIVED` immutability, mid-attempt `v2` replacement isolation, and `0`-question subtopic handling).
  - Rollback compatibility: `evolvia-backend:v1.1-local` with normal production Flyway configuration (`SPRING_PROFILES_ACTIVE=prod`) validated `V0_1`–`V12`, booted in `2.29s`, and passed registration, login, profile, `ROLE` assessment (`76` questions), history, and recommendations (`HTTP 200`). Staggered sequence: deploy Backend V1.2 first, then Frontend V1.2 (`V1.2` frontend on `V1.1` backend returns `400` on `/api/v1/assessments/coverage`).
  - Frontend: **15/15** unit tests passing (`npm test`), `oxlint` **0 warnings, 0 errors**, clean `tsc -b && vite build`.
  - 512 MB Docker & Playwright E2E: `evolvia-backend:v1.2-local` under `-m 512m --memory-swap 512m` measured **302.2 MiB / 512 MiB (59.02%)** idle and **318.2 MiB / 512 MiB (62.15%)** post-workload (`OOMKilled=false`, `RestartCount=0`); Playwright E2E on `http://localhost:5173` verified `V1.2` footer, Topic isolation, Skill `MEASURED` promotion, all pages, `360px`/`390px`/`768px`/`1280px` responsiveness, and 0 page/5xx errors.
- **Production Deployment, Direct Neon SQL Audit & UAT**:
  - Merged `release/v1.2.0` (`819d3c2`) → `master` (`741965a`, docs finalized on `master`), backend deployed first to Render (`https://evolvia-backend-wejf.onrender.com`, `/actuator/info` `1.2.0`), then frontend deployed to Cloudflare Pages (`https://evolvia-careertwin-ai.pages.dev`, `V1.2` footer) with auto-deployments restored.
  - Direct Neon PostgreSQL 16 verification confirmed **13** successful Flyway migrations (`V0_1`–`V12`), `3` roles, `10` skills, `40` topics, `120` subtopics, `39` prerequisites, `160` published questions (`53 EASY`, `67 MEDIUM`, `40 HARD`), `32` learning resources, `35` users & `24` attempts preserved, `0` duplicate published groups, `0` duplicate active roadmaps, and `0` invalid scope combinations.
  - Live production smoke tests (Playwright + same-origin proxy API), **19/19** local manual UAT checks, and **11/11** production manual UAT checks passed.
  - User-approved V1.2-specific database backup waiver documented (production Neon held disposable test data only; data-loss risk accepted for V1.2).
  - 160-question bank underwent automated structural validation only (no independent human peer review); `72` subtopics have 1 question and `6` have 0 questions; evidence thresholds are heuristic and do not establish mastery; V1.2 does not implement longitudinal mastery tracking; INR 0 free-tier cold-start limitations remain; local Docker memory is not a production capacity guarantee; backend-first deployment is required.

## [1.1.0] - 2026-12-02
### Released (V1.1.0 – Skill, Topic, Subtopic & Prerequisite Intelligence Foundation)
- **Additive Flyway Migrations (`V7`–`V9`)**:
  - `V7__taxonomy_schema.sql`: Added `skill_topics` (40 topics), `skill_subtopics` (120 subtopics), and `concept_prerequisites` (explicit nullable FKs + strict XOR `CHECK` constraints supporting `SKILL`, `TOPIC`, and `SUBTOPIC` nodes, self-loop prevention, and unique edge indexing), plus nullable `topic_id`/`subtopic_id` columns on `questions` and `learning_resources` enforced by composite FKs `(topic_id, skill_id)` and `(subtopic_id, topic_id, skill_id)`.
  - `V8__taxonomy_seed.sql`: Seeded 40 topics and 120 subtopics across all 10 existing skills with explicit `learning_objective`s, separating Java concurrency (`java.concurrency`) from Spring/JPA persistence (`java.spring-persistence`), and 39 `REQUIRED`/`RECOMMENDED` prerequisite edges forming an acyclic DAG.
  - `V9__taxonomy_resource_question_mapping.sql`: Mapped 18 focused single-topic `learning_resources` (preserving 14 broad/multi-topic resources at `topic_id = NULL`) and all 60 active `questions` to their topics and subtopics.
- **Taxonomy Backend Module (`com.evolvia.backend.taxonomy`)**:
  - Added read-only entities, N+1-free batch repositories, `PrerequisiteGraphService` (3-color DFS cycle detection + Kahn's topological sort keeping `REQUIRED` vs `RECOMMENDED` semantically distinct), `TaxonomyService`, and `TaxonomyController` (`/api/v1/skills`, `/api/v1/skills/{skillId}/taxonomy`, `/api/v1/taxonomy/topics/{topicId}`, `/api/v1/taxonomy/subtopics/{subtopicId}`, `/api/v1/taxonomy/careers/{roleId}`).
  - Preserved V1.0 scoring, career recommendations, skill gaps, roadmaps, and `CompetencyResolutionService` skill-level `MEASURED`/`UNKNOWN` semantics while keeping topic/subtopic `masteryStatus` honestly `UNKNOWN`.
- **Skill Explorer Frontend (`SkillExplorerPage.tsx`, `SkillDetailPage.tsx`)**:
  - Added `/skills` and `/skills/:skillId` routes in `App.tsx` and `Skill Explorer` navigation in `AppShell.tsx` with category/text filtering, accessible Topic → Subtopic accordions (`aria-expanded`/`aria-controls`), `REQUIRED` vs `RECOMMENDED` prerequisite badges, honest `UNKNOWN` topic mastery indicators, and separated skill-wide (`topicId === null`) vs topic-focused resources.
- **Verification & Release Notes**:
  - Added `PrerequisiteGraphServiceTest` (5), `TaxonomyControllerTest` (5), and Testcontainers PostgreSQL 16 `TaxonomyMigrationAndIntegrityTest` (3: fresh `V0_1`–`V9` + Hibernate `ddl-auto: validate` + DAG acyclicity, DB constraint rejections, and V1.0 `V0_1`–`V6` → `V9` upgrade preserving student data) — **66/66** backend tests passing.
  - Frontend: **11/11** tests passing (including `SkillExplorer` helpers and `AbortError` timeout regression test), `oxlint` **0 warnings, 0 errors**, `tsc -b && vite build` clean; `SkillDetailPage` missing-parameter loading guard and `AppShell` `V1.1` footer update.
  - Local regression root cause documented: stale V1.0 `java -jar` process (`PID 36384`) on port `8080` with leaked sockets caused `/api/v1/dashboard`, `/api/v1/recommendations`, and `/api/v1/skills` to hang until replaced with the V1.1 backend; expected `404` on `GET /api/v1/profile` before onboarding and `401` on initial unauthenticated `POST /api/v1/auth/refresh` remain normal browser-console entries.
  - Production deployment (`https://evolvia-careertwin-ai.pages.dev`, `https://evolvia-backend-wejf.onrender.com`, Neon PostgreSQL 16 `V7`–`V9`) verified via live API counts (`10` skills, `40` topics, `120` subtopics, `60` questions, `32` resources), Playwright smoke tests, and user UAT. **User-approved exception (V1.1.0 only)**: pre-migration Neon backup/restore gate explicitly waived by the user as no critical student data required preservation at this stage.

## [1.0.0] - 2026-12-02
### Released (V1.0.0 – Cloud-Deployed Career Intelligence MVP)
- **Cold-Start UX & Session Resilience (`api.ts`, `AuthProvider.tsx`, `ProtectedRoute.tsx`)**:
  - Added bounded backoff retries (2 retries: `1500ms`, `3000ms`) strictly for safe/idempotent `GET`/`HEAD`/`OPTIONS` requests on transient `502`/`503`/`504` or fast network failures.
  - Kept non-idempotent write operations (`POST`/`PUT`/`PATCH`/`DELETE`) single-attempt (never blindly retried) while surfacing `"Evolvia is waking up. Our server may take a minute to start. Please try again shortly."` and preserving form/assessment state.
  - Fixed `refreshAccessToken()` `navigator.locks` short-circuit so an expired in-memory `accessToken` still exchanges the `HttpOnly` refresh cookie, and preserved route/session on transient `502`/`503`/`504` during page reload with a `Retry connection` option.
  - Added retry actions on `DashboardPage`, `CareerIntelligencePage`, and `HealthPage`.
- **UI & Branding Consistency**:
  - Updated `AppShell.tsx` footer to `V1.0`, `LandingPage.tsx` copy to reflect implemented V1.0 capabilities, `HealthPage.tsx` to environment-agnostic `System Services`, and removed outdated `LoginPage.tsx` in-memory refresh warning.
- **Security Hardening (`RateLimitingFilter.java`, `SecurityConfig.java`, `application-prod.yml`, `functions/api/[[path]].ts`)**:
  - Added layered auth rate limiting on `POST /api/v1/auth/{login,register}`: per-IP (`20/min`), per-normalized-account SHA-256 (`10/min`, 60s auto-expiring window), and global auth burst (`120/min`) so forged `X-Forwarded-For` headers or rotating IPs cannot bypass `429 RATE_LIMIT_EXCEEDED` + `Retry-After`.
  - Stripped client-supplied forwarding headers (`x-forwarded-for`, `forwarded`, `x-real-ip`, `true-client-ip`) in Cloudflare Pages Functions proxy, disabled duplicate servlet filter registration via `FilterRegistrationBean`, and switched `server.forward-headers-strategy` to `native` (`RemoteIpValve`).
- **Timestamp Precision Fix (`StudentProfile.java`)**:
  - Truncated `Instant.now()` to `ChronoUnit.MICROS` in `@PrePersist`/`@PreUpdate` so in-memory `createdAt`/`updatedAt` match database `TIMESTAMPTZ(6)` precision on Linux nanosecond clocks, resolving the 1-microsecond `ProfileControllerTest` flake on CI (`5364d5d`).
- **Automated Tests & CI**:
  - Added `RateLimitingFilterTest` (4 tests) and `SecurityHardeningAndRefreshTest#forgedForwardedForDoesNotBypassLoginRateLimit` (**53/53** backend tests passing; GitHub Actions run `46737332215` green).
  - Added `frontend/tests/api-cold-start.test.ts` (**4/4** passing via `node --test`), wired `"test"` script in `frontend/package.json`, and integrated into `.github/workflows/ci.yml` (`Node 24`); `oxlint` 0 warnings/errors; `vite build` clean.
  - Adjusted `AppShell.tsx` desktop nav breakpoint from `md` (`768px`) to `lg` (`1024px`) to prevent horizontal header overflow on `768px` tablet viewports.

## [0.9.0] - 2026-11-30
### Added (V0.9 – Production Readiness & Zero-Cost Deployment Prep)
- **Persistent Authentication (`V6__refresh_tokens.sql`, `RefreshTokenService`, `AuthController`)**:
  - Added `HttpOnly` refresh token cookies (`evolvia_refresh`) backed by SHA-256 hashed tokens in PostgreSQL (`refresh_tokens`), single-use rotation, family-wide reuse detection (`401 REFRESH_TOKEN_REUSED`), and server-side revocation on `POST /api/v1/auth/logout`.
  - Frontend `AuthProvider` + `api.ts` restore sessions on full page reload via `POST /api/v1/auth/refresh`, deduplicate concurrent refreshes, synchronize cross-tab logout via `BroadcastChannel`, and surface cold-start/network timeouts cleanly.
- **Security & Observability (`RateLimitingFilter`, `RequestLoggingFilter`, `SecurityConfig`)**:
  - Added fixed-window rate limiting (`429 RATE_LIMIT_EXCEEDED` with `Retry-After`) on auth, assessment, and roadmap write endpoints.
  - Added `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Content-Security-Policy`, `1 MB` request limits, `X-Request-Id` correlation logging, and Actuator `liveness`/`readiness` probes.
- **Concurrency & Production Config**:
  - Serialized concurrent initial roadmap creation by locking the `User` row (`findByIdForUpdate`) before checking `findActiveForUpdate`.
  - Added `application-dev.yml`, `application-prod.yml` (512 MB HikariCP tuning), `backend/Dockerfile` (`-Xms128m -Xmx256m -XX:+UseSerialGC`), `frontend/Dockerfile` + `nginx.conf`, Cloudflare Pages Functions same-origin proxy (`frontend/functions/`), `render.yaml`, and `.github/workflows/ci.yml`.
- **Documentation & Verification**:
  - Created `docs/DEPLOYMENT.md`, `docs/SECURITY.md`, `docs/TESTING.md`, `docs/OPERATIONS.md`.
  - Verified 46/46 backend tests, `oxlint` (0 warnings/errors), `vite build`, `npm audit --omit=dev` (0 vulnerabilities), 512 MB Docker container test (296.5 MiB / 512 MiB), PostgreSQL 16 backup/restore drill, and live Playwright E2E reload/logout verification.

## [0.5.0] - 2026-11-30
### Added (V0.5 – Personalized Learning Roadmap & Integrated Dashboard)
- Database migrations (`V4__roadmap_schema.sql`, `V5__learning_resource_catalogue.sql`):
  - `learning_resources` (32 curated, freely accessible resources across all 10 skills, spanning `EASY`/`MEDIUM`/`HARD` and `DOCUMENTATION`/`TUTORIAL`/`INTERACTIVE`/`EXERCISE`/`VIDEO`).
  - `roadmaps` with partial unique index `uq_roadmaps_user_role_active` enforcing at most one `ACTIVE` roadmap per `(user_id, role_id)`.
  - `roadmap_items` with task types (`ASSESS_FIRST`, `LEARN`, `PRACTICE`, `MAINTAIN`, `REASSESS`), lifecycle states (`NOT_STARTED`, `IN_PROGRESS`, `READY_FOR_REASSESSMENT`, `NEEDS_FURTHER_LEARNING`, `REQUIREMENT_MET`), weekly milestone estimates, and assessment provenance.
  - `roadmap_revisions` archiving superseded roadmaps on regeneration.
- Backend (`com.evolvia.backend.roadmap`, `com.evolvia.backend.dashboard`):
  - `RoadmapService` consuming `CompetencyResolutionService` and `SkillGapService` directly (zero duplicate formulas), enforcing prerequisite-aware prioritization, alternative resource selection on regeneration, equivalent task completion transfer, and outdated-evidence detection.
  - `LearningPromptService` generating deterministic, template-based 7-step AI tutoring prompts without external LLM APIs, PII, or assessment answer keys.
  - `RoadmapController` (`POST /api/v1/roadmaps`, `GET /api/v1/roadmaps`, `GET /api/v1/roadmaps/{id}`, `PATCH /api/v1/roadmaps/{id}/items/{itemId}`, `GET /api/v1/roadmaps/{id}/prompts/{skillId}`, `POST /api/v1/roadmaps/{id}/regenerate`).
  - `DashboardService` & `DashboardController` (`GET /api/v1/dashboard`) aggregating profile, latest assessment, validated competencies, career recommendations, selected career goal, active roadmap, current objective, and next recommended action.
  - Added `PATCH` to `CorsConfig` allowed methods.
- Frontend (`src/pages/RoadmapPage.tsx`, `RoadmapDetailPage.tsx`, `RoadmapHistoryPage.tsx`, `DashboardPage.tsx`, `src/features/roadmap/`):
  - Career target selector (any role, not forced to top match), weekly pacing timeline, curated resource links, copyable AI tutoring prompts, task lifecycle controls, outdated-evidence regeneration banner, and integrated Career Digital Twin dashboard.
- Tests: 40/40 backend tests passing (`./mvnw verify -Dspring.profiles.active=test`), frontend `oxlint` (0 warnings/errors) + `vite build`, and 2-student Playwright Chrome E2E verification.

## [0.4.0] - 2026-11-30
### Added (V0.4 – Career Recommendation & Skill-Gap Intelligence Engine)
- Competency resolution (`CompetencyResolutionService`, `ResolvedSkillCompetency`, `EvidenceStatus`):
  - Single-query `JOIN FETCH` resolution of latest validated skill scores across `SUBMITTED` attempts (`submittedAt DESC, attempt.id DESC`), ignoring `STARTED` attempts and self-reported profile skills.
  - Explicit separation of unassessed (`UNKNOWN`) skills from measured `0.00` scores.
- Skill-gap & matching engine (`com.evolvia.backend.skillgap`, `com.evolvia.backend.career`):
  - `GET /api/v1/recommendations` returning all 3 career roles with `measuredMatch`, `assessmentCoverage`, `coverageAdjustedScore`, 60% minimum coverage heuristic (`SUFFICIENT_EVIDENCE` vs `INSUFFICIENT_EVIDENCE`), deterministic ranking, separate `interestAligned`, strengths, improvement areas, unassessed skills, and explainable summaries.
  - `GET /api/v1/skill-gaps/{roleId}` returning prioritized measured gaps (`NEEDS_IMPROVEMENT`), assessment-first `UNKNOWN` skills (`null` gap/priority), `REQUIREMENT_MET` strengths, and source assessment provenance (`sourceAttemptId`, `assessedAt`).
- Frontend Career Intelligence UI:
  - `CareerIntelligencePage` (`/careers`) with Recharts comparison chart, role match cards, coverage progress bars, and insufficient-evidence empty states.
  - `SkillGapDetailPage` (`/careers/:roleId/gaps`) with Recharts current-vs-required proficiency chart, prioritized gaps, unassessed skill callouts, and source assessment links.
- Automated tests: 34 backend tests passing (`SkillGapServiceUnitTest`: 4, `CareerIntelligenceControllerTest`: 5, plus 25 V0.1–V0.3 regression tests), clean frontend `oxlint` + `vite build`, and full Playwright Chrome E2E verification across 2 distinct student profiles and mobile responsive layout.

## [0.3.0] - 2026-11-30
### Added (V0.3 – Skill Assessment Engine)
- Flyway `V2__assessment_schema.sql` and `V3__question_bank.sql` (3 roles, 10 skills, 60 MCQs), server-graded assessment engine, and Recharts results/history UI.

## [0.2.0] - 2026-11-29
### Added (V0.2 – Authentication & Student Profiling)
- `V1__schema.sql`, BCrypt + HS256 JWT auth, `STUDENT`-only registration, student profile API, and React SaaS UI.

## [0.1.0] - 2026-11-29
### Added (V0.1 – Project Foundation)
- Root `.gitignore`, `.env.example`, Spring Boot 3.4.13 / Java 21, PostgreSQL 16 + Flyway baseline, Security + CORS, and health UI.
