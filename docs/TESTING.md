# Testing & Verification Report (V0.9)

## 1. Automated Test Suite
- **Backend (`./mvnw verify -Dspring.profiles.active=test`)**: **53/53 passing** (0 failures, 0 errors, 0 skipped), verified locally on macOS, inside Linux `eclipse-temurin:21-jdk-jammy` (5x repeated `ProfileControllerTest` + reverse/random order), and on GitHub Actions CI (`46737332215` on `5364d5d`):
  - `AuthControllerTest` (7): Registration, `STUDENT`-only enforcement, login, invalid creds.
  - `SecurityHardeningAndRefreshTest` (5): `HttpOnly` refresh cookie, single-use rotation, family-wide reuse detection, explicit CSRF header/Origin/`Sec-Fetch-Site` rejection (`403`), logout revocation, security headers, `429` rate limiting, and forged `X-Forwarded-For` non-bypass.
  - `RateLimitingFilterTest` (4): Forged single/multi-hop `X-Forwarded-For` resistance, per-account isolation & 60s window expiration, global auth burst limit, bounded `< 10,000` bucket storage, and request body preservation.
  - `ProfileControllerTest` (4): 404 before onboarding, CRUD, cross-user isolation.
  - `AssessmentControllerTest` (8): Start, no answer-key leakage, server scoring, concurrent/duplicate submission protection, history.
  - `CareerIntelligenceControllerTest` (5): 60% coverage threshold, recommendations, skill gaps, isolation.
  - `SkillGapServiceUnitTest` (4): Mathematical formula verification.
  - `LearningPromptServiceTest` (2): Deterministic 7-step prompts, zero PII, `UNKNOWN` handling.
  - `RoadmapControllerTest` (7): No-history `ASSESS_FIRST`, 2-student divergence, task completion vs competency separation, invalid manual mastery rejection (`400`/`409`), unrelated assessment isolation, competency regression, idempotent duplicate roadmap creation (`200 OK` without archiving), archival & regeneration.
  - `SecurityConfigTest` & `BackendApplicationTests` (7): Context load & access control.
- **Frontend (`node --test tests/api-cold-start.test.ts && npm run lint && npm run build`)**: `4/4` cold-start resilience tests passing (bounded `GET` retries on `502`/`503`, non-retry on `POST`, session preservation on `504` refresh); `oxlint` **0 warnings, 0 errors**; `tsc -b && vite build` clean.

## 2. Live Browser E2E Verification (Playwright + Chrome + PostgreSQL 16)
- `verify-v09.mjs`:
  - Registration → Login → Onboarding → Full page reload (`page.reload()`) preserves session on `/dashboard` and `/roadmap/:id`.
  - Assessment → Roadmap generation → Logout → `/dashboard` redirects to `/login`.
  - Independent Student 2 (`Bob V09`) verified; `mobileOverflow: false` (`390×844`); `Unexpected console errors: 0`.

## 3. Infrastructure & Reliability Verification
- **512 MB Container Test**: `docker run -m 512m --memory-swap 512m` with `SPRING_PROFILES_ACTIVE=prod` → `/actuator/health` `UP` (`liveness`, `readiness`), idle **288.9 MiB**, post-workload **313.5 MiB / 512 MiB (61.23%)**, `RestartCount=0`, `OOMKilled=false`, avg latency `35 ms`, max `70 ms`.
- **PostgreSQL 16 Concurrency Verification**: 4 simultaneous identical `POST /api/v1/roadmaps` requests (`[201,200,200,200]`, 1 distinct ID, 1 `ACTIVE`, 0 `ARCHIVED`, 1 total history), 4 simultaneous `PATCH`es (`[200,200,200,200]`), 3 simultaneous regenerations (`[409,409,201]`, 1 `ACTIVE`), 2 simultaneous refresh rotations (`[200,401]`, zero `500`s).
- **Container Scan (`docker scout quickview`)**: `evolvia-backend:v1.0-cand` (`2C 0H 52M 8L`, 0C/0H base image `eclipse-temurin:21-jre-jammy`); `evolvia-frontend:v1.0-cand` (`1C 1H 0M 0L`, `nginx:alpine-slim` local fallback).
- **PostgreSQL 16 Backup & Restore Drill**: `pg_dump -Fc` + `pg_restore` into disposable `evolvia_restore_test` verified `10` skills, `3` roles, `60` questions, `32` resources, `13` student profiles, `13` submitted attempts, `78` skill scores, `12` active roadmaps, `7` archived roadmaps, `7` revisions.
- **Live Production Rate-Limiting Verification (Render + Cloudflare Pages)**: Bounded 12-request `POST /api/v1/auth/login` probes with rotating forged `X-Forwarded-For` headers returned `[10 × 401, 2 × 429]` with `Retry-After` (`54s` direct Render, `58s` Pages proxy) and `RATE_LIMIT_EXCEEDED`, while a separate student email returned `401` (unblocked).
- **Neon Production Database Verification**: Manually verified by user in Neon SQL Editor (all 7 Flyway migrations, `10` skills, `3` roles, `60` questions, `32` resources, zero duplicate active roadmaps).

## 4. V1.1 Local Verification (Taxonomy & Prerequisite DAG)
- **Backend (`./mvnw verify -Dspring.profiles.active=test`)**: **66/66** tests passing (`53` V1.0 tests + `5` `PrerequisiteGraphServiceTest` + `5` `TaxonomyControllerTest` + `3` Testcontainers `postgres:16-alpine` `TaxonomyMigrationAndIntegrityTest`).
  - `TaxonomyMigrationAndIntegrityTest`: Verified fresh `V0_1`–`V9` Flyway migration + Hibernate `ddl-auto=validate` (`10` skills, `40` topics, `120` subtopics, `39` prerequisites, `60` mapped questions, `18` topic-mapped + `14` broad skill-level resources, acyclic DAG), DB constraint rejections (cross-skill composite FK, duplicate slug, dangling prerequisite FK, polymorphic XOR violation, self-loop), and V1.0 (`V0_1`–`V6`) → `V9` upgrade preserving representative student data.
- **Frontend (`npm test && npm run lint && npm run build`)**: `10/10` tests passing (`4` cold-start resilience + `6` Skill Explorer taxonomy/filtering/competency/error tests), `oxlint` **0 warnings, 0 errors** (39 files), `tsc -b && vite build` clean.
- **V1.1 Playwright E2E & Responsive Verification**: Verified against production-built frontend + `evolvia-backend:v1.1-local` (`SPRING_PROFILES_ACTIVE=prod`) + PostgreSQL 16 across Scenarios 1–5 (new student onboarding, existing student with `MEASURED` skill vs `UNKNOWN` topic mastery, Java/Python/SQL/ML exploration with keyboard-accessible accordions, V1.0 assessment/career/roadmap/reload regression, `360px`/`390px`/`768px`/`1280px` with zero horizontal overflow and zero unexpected console errors).
- **V1.1 512 MB Container Memory Measurement**: `docker run -m 512m --memory-swap 512m` with `SPRING_PROFILES_ACTIVE=prod` → idle **296.6 MiB / 512 MiB (57.94%)**, post-E2E workload **322.9 MiB / 512 MiB (63.07%)**, `RestartCount=0`, `OOMKilled=false`.


## V1.2 Local Verification Summary (`release/v1.2.0`)
- Backend: `./mvnw verify -Dspring.profiles.active=test` -> **76/76** tests passed (including `QuestionSelectionEngineTest`, `GranularScoringServiceTest`, `GranularAssessmentControllerTest`, and Testcontainers PostgreSQL 16 `TaxonomyMigrationAndIntegrityTest` covering fresh `V0_1`–`V12`, `PUBLISHED`→`SUPERSEDED`→`ARCHIVED` immutability, and `V0_1`–`V6` → `V12` upgrade).
- Rollback compatibility: `evolvia-backend:v1.1-local` with normal production Flyway config (`SPRING_PROFILES_ACTIVE=prod`) validated `V0_1`–`V12`, booted in `2.29s`, and passed registration, login, profile, `ROLE` assessment (`76` questions), history, and recommendations (`HTTP 200`).
- Frontend: `npm test` -> **15/15** tests passed; `oxlint` -> **0 warnings, 0 errors**; `tsc -b && vite build` clean.
- 512 MB Docker & Playwright E2E: `evolvia-backend:v1.2-local` under `-m 512m --memory-swap 512m` measured **302.2 MiB / 512 MiB (59.02%)** idle and **318.2 MiB / 512 MiB (62.15%)** post-workload (`OOMKilled=false`, `RestartCount=0`); Playwright E2E on `http://localhost:5173` verified `V1.2` footer, Topic isolation, Skill `MEASURED` promotion, all pages, `360px`/`390px`/`768px`/`1280px` responsiveness, and 0 page/5xx errors.

## V1.2.0 Production Release Verification (`master`)
- Production Neon PostgreSQL 16 (direct SQL): **13** successful Flyway migrations (`V0_1`–`V12`), `3` roles, `10` skills, `40` topics, `120` subtopics, `39` prerequisites, `160` published questions (`53 EASY`, `67 MEDIUM`, `40 HARD`), `32` resources, `35` users & `24` attempts preserved, `0` duplicate published groups, `0` duplicate active roadmaps, `0` invalid scope combinations.
- Production smoke tests (`https://evolvia-careertwin-ai.pages.dev` + `https://evolvia-backend-wejf.onrender.com`): Auth/CSRF/refresh rotation/logout, all 5 scopes, `0`-question subtopic guard (`409`), answer-key non-leakage, duplicate-submit `409`, topic isolation, `SKILL` `MEASURED` promotion, roadmap `outdatedEvidence` + regeneration, and Playwright responsive checks (`360px`/`390px`/`768px`/`1280px`, `0` page/`5xx` errors) all passed.
- UAT: **19/19** local manual UAT checks and **11/11** production manual UAT checks approved by project owner.

## V1.4 Local Verification Summary (`release/v1.4.0`)
- Backend: `./mvnw verify -Dspring.profiles.active=test -B` -> **92/92** tests passed (including `WeaknessDetectionAndReassessmentTest`, `MasteryEstimationEngineTest` $O(N \log N)$ oracle equivalence, and PostgreSQL 16 Testcontainers `V0_1`–`V17` + `V12 -> V17` upgrade + `400`-question validation).
- Frontend: `npm test` -> **20/20** tests passed; `oxlint` -> **0 warnings, 0 errors**; `npm audit --omit=dev --audit-level=critical` -> **0 vulnerabilities**; `tsc -b && vite build` clean.
- Automated Release Acceptance (`./scripts/run-acceptance.sh`): **5/5** passed (`11.7s`) against isolated PG16 + 512 MiB `evolvia-backend:acceptance` (`1.4.0`) + `vite preview`.
- 512 MiB Docker Benchmark (`-m 512m --memory-swap 512m`, `OOMKilled=false`, `RestartCount=0`):
  - Memory: **314.2 MiB** idle (`61.36%`), **355.6 MiB** post-workload (`69.46%`), **362.21 MiB** cgroup peak (`70.74%`).
  - Backfill: **`614/614`** submitted attempts completed in **`5.99 s`** from restart (`3.34 s` to `/actuator/health`).
  - Latencies (`10` / `100` / `500` assessments): `submit` `78.9 / 39.9 / 112.5 ms`; `diagnostics` p50/p95 `9.1–12.6 / 12.9–15.6 ms` (warmed); `4` concurrent submits `32.4–54.6 ms`.

## V1.3 Local Verification Summary (`release/v1.3.0`)
- Backend: `./mvnw verify -Dspring.profiles.active=test` -> **90/90** tests passed (including `MasteryEstimationEngineTest`, `CompetencyControllerAndLifecycleTest`, and Testcontainers PostgreSQL 16 `TaxonomyMigrationAndIntegrityTest` covering `V0_1`–`V15` and `V12 -> V15` upgrade).
- Frontend: `npm test` -> **20/20** tests passed; `oxlint` -> **0 warnings, 0 errors**; `npm audit --omit=dev --audit-level=critical` -> **0 vulnerabilities**; `tsc -b && vite build` clean.
- Automated Release Acceptance Suite (`./scripts/run-acceptance.sh`):
  - Single-command isolated verification booting disposable PostgreSQL 16 + 512 MiB `evolvia-backend` + `vite preview` and executing [release-acceptance.spec.ts](file:///Volumes/study/Projects/evolvia/frontend/e2e/release-acceptance.spec.ts) (**5/5** tests passed: auth/onboarding/refresh/logout, Mastery & Skill Explorer unified scope configuration, assessment submission + Mastery update + Career Match + Skill Gaps + Roadmap regeneration, cross-user authorization isolation, and `360px`/`768px`/`1280px` responsive layouts).
  - Use `--smoke` (`./scripts/run-acceptance.sh --smoke`) for the fast `@smoke` subset.
  - **Manual UAT Policy (V1.3+)**: Repetitive functional regression checks are automated; project-owner manual UAT is scoped to **2–5 minutes** covering visual appearance, usability, newly introduced functionality, and subjective product experience.
- V1.2 Rollback Compatibility: `evolvia-backend:v1.2-local` booted with Flyway enabled against `V14`-migrated PostgreSQL 16 (`/actuator/info` = `1.2.0`), completed register, login, profile, `ROLE` assessment (`10` MCQs), submit, recommendations, and roadmap flows; subsequent V1.3 boot reconstructed missing competency events (`events=10`) via startup backfill.
- 512 MiB Docker Synthetic Workload Benchmark (`evolvia-backend:v1.3-local`, `-m 512m --memory-swap 512m`, `OOMKilled=false`, `RestartCount=0`):
  - Memory: **308.7 MiB / 512 MiB (60.29%)** idle -> **358.8 MiB / 512 MiB (70.07%)** post-workload; non-blocking restart to `/actuator/health` = **3.32 s**.
  - Latencies (`0` / `10` / `100` / `500` completed assessments):
    - `0` assessments: overview p50/p95 **9.4 / 27.4 ms**, skill detail p50/p95 **6.1 / 11.1 ms**.
    - `10` assessments: submit **87.3 ms**, overview p50/p95 **7.4 / 10.9 ms**, skill detail p50/p95 **5.5 / 6.9 ms**.
    - `100` assessments: submit **51.8 ms**, overview p50/p95 **6.1 / 8.1 ms**, skill detail p50/p95 **4.4 / 5.3 ms**.
    - `500` assessments: submit **102.7 ms**, overview p50/p95 **5.2 / 8.0 ms**, skill detail p50/p95 **3.7 / 4.1 ms**.
    - 4 concurrent submissions: **40.4, 57.5, 36.9, 49.4 ms** (0 errors).
- Playwright E2E (`http://localhost:5173` -> `localhost:8080` `1.3.0`, local PG16 `V14` with existing student data preserved): verified `/competencies`, `V1.3` footer, longitudinal updates, Career Match, Roadmap, `360px`/`390px`/`768px`/`1280px` responsiveness, and `0` page/`5xx` errors.
