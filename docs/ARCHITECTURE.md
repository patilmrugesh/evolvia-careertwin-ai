# Architecture
Status: proposed design, not implemented.

## Stack and decisions
Java 21, Maven, stable compatible Spring Boot 3.x (3.4.13); Spring Web, Security, Data JPA, Validation, Actuator, PostgreSQL driver, Flyway (`flyway-core` + `flyway-database-postgresql`), JJWT (`0.12.6`), Lombok (compile-time only). React, TypeScript, Vite, Tailwind CSS v4 (`@tailwindcss/vite`), `clsx`/`tailwind-merge`/`lucide-react` (shadcn/ui conventions), React Router, Recharts. JUnit, Mockito, Testcontainers and Playwright. Docker Compose for local PostgreSQL 16. Pin resolved versions in build files and lockfiles.

Use a modular monolith: one backend deployment, feature boundaries, one relational database. No Python service or LLM in V1. Spring AI and Python may be introduced later when justified.

```mermaid
flowchart TD
  UI[React browser] -->|HTTPS JSON| SEC[Spring Security]
  SEC --> C[REST controllers]
  C --> S[Feature services]
  S --> R[JPA repositories]
  R --> DB[(PostgreSQL)]
```

## Packages
`com.evolvia.backend`: `auth`, `user`, `profile`, `assessment`, `career`, `skillgap`, `roadmap` (V0.5), `dashboard` (V0.5), `config`, `common`. Within features use controller/service/repository/entity/dto as needed. Controllers validate DTOs; services enforce rules and transaction boundaries; repositories query data. Never return entities directly. Cross-feature access via services/repositories without circular dependencies.
Frontend: `src/features/{auth,profile,assessment,career,roadmap,dashboard}`, `components`, `pages`, `services`, `types`. Central API client handles errors and authentication. Do not duplicate scoring in UI. Recharts renders skill-wise assessment scores, career comparisons, and current-vs-required skill-gap charts.

## Security
Public: `GET /actuator/health/**`, `POST /api/v1/auth/{register,login,refresh,logout}`. Other APIs require valid short-lived HS256 JWT (`900s` in prod, kept in module memory); full page reloads restore sessions via `HttpOnly` `evolvia_refresh` cookie (`refresh_tokens` stores SHA-256 hashes with single-use rotation and family-wide reuse detection). BCrypt passwords (strength 12), `STUDENT`-only public registration (`403` on privileged roles), CORS exact origins (`allowCredentials=true`), `SameSite=Lax` + Cloudflare Pages Functions same-origin proxy in production, fixed-window rate limiting (`429`), security headers (`nosniff`, `DENY`, `CSP`), `X-Request-Id` correlation logging, and `show-details: never` on Actuator health. Do not log credentials or tokens.

## Intelligence algorithm v1
Each skill score = `100 × correct answers / questions for that skill` in the latest `SUBMITTED` attempt containing that skill (resolved deterministically via `submitted_at DESC, attempt_id DESC`). Unassessed skills resolve to `UNKNOWN` (never treated as a measured `0.00`). Self-reported profile skills are never mixed into validated scores.

### Mathematical Formulas (V0.4)
- **Skill achievement**: $\text{achievement} = \min\left(\frac{\text{studentScore}}{\text{requiredLevel}}, 1\right)$
- **Weighted contribution**: $\text{weightedContribution} = \text{weight} \times \text{achievement}$
- **Measured weight & coverage**: $\text{measuredWeight} = \sum_{\text{measured}} \text{weight}$, $\quad \text{assessmentCoverage} = \frac{\text{measuredWeight}}{\text{totalWeight}} \times 100$
- **Measured match** (when $\text{measuredWeight} > 0$, else `null`): $\text{measuredMatch} = \frac{\sum \text{weightedContribution}}{\text{measuredWeight}} \times 100$
- **Coverage-adjusted ranking score**: $\text{coverageAdjustedScore} = \frac{\sum \text{weightedContribution}}{\text{totalWeight}} \times 100 = \text{measuredMatch} \times \frac{\text{assessmentCoverage}}{100}$
- **Skill gap** (measured skills only; `null` if `UNKNOWN`): $\text{gap} = \max(\text{requiredLevel} - \text{studentScore}, 0)$
- **Improvement priority** (measured skills only; `null` if `UNKNOWN`): $\text{priority} = \frac{\text{weight} \times \text{gap}}{\text{requiredLevel}}$

### Worked Example (Full Stack Developer)
Assume `role_skills` targets: Java (`weight=25, required=75`), JavaScript (`25, 75`), HTML/CSS (`15, 70`), REST (`15, 70`), SQL (`10, 70`), Git (`10, 65`) → `totalWeight = 100`.
Suppose a student has measured scores: Java `100` (capped at `1.0`), JavaScript `50`, HTML/CSS `70`, REST `UNKNOWN`, SQL `0`, Git `65`:
- `measuredWeight = 25 + 25 + 15 + 10 + 10 = 85` → `assessmentCoverage = 85.00%` (`>= 60%` → `SUFFICIENT_EVIDENCE`).
- Contributions: Java `25 × 1.0 = 25.00`, JS `25 × (50/75) = 16.6667`, HTML/CSS `15 × 1.0 = 15.00`, SQL `10 × 0 = 0.00`, Git `10 × 1.0 = 10.00` → Sum = `66.6667`.
- `measuredMatch = 66.6667 / 85 × 100 = 78.43%`, `coverageAdjustedScore = 66.67%`.
- Gaps & priorities: SQL (`gap=70, priority=10×70/70=10.00`), JS (`gap=25, priority=25×25/75=8.33`), REST (`UNKNOWN, gap=null, priority=null`).

### Coverage Threshold, Ranking Strategy & Limitations
- **60% minimum coverage heuristic**: Roles with `assessmentCoverage < 60%` are labeled `INSUFFICIENT_EVIDENCE` (`eligibleForRanking = false`) so partial 1-skill tests cannot appear as reliable top recommendations. This threshold is an MVP heuristic, not a statistically validated confidence interval.
- **Ranking**: Eligible roles rank by `coverageAdjustedScore DESC`, `measuredMatch DESC`, `assessmentCoverage DESC`, `roleId ASC`. Ineligible roles follow (`rank = null`).
- **Interest alignment & limitations**: `interestAligned` is computed from profile interests and displayed separately without altering technical scores. Scores reflect alignment with curated V1 role targets only and do not predict hiring probability.

### Data Flow & Scalability
`CareerRecommendationController` / `SkillGapController` → `CompetencyResolutionService` (1 `JOIN FETCH` query across `SUBMITTED` attempts, zero N+1) → `SkillGapService.evaluateRole` (shared deterministic evaluator) → `CareerRecommendationService` (ranking + interest alignment + summaries). No calculated match/gap rows are redundantly persisted. As per-student attempt history grows large, `CompetencyResolutionService` can switch to a PostgreSQL `DISTINCT ON (skill_id)` query backed by `idx_assessment_attempts_user_submitted` without changing service contracts.

### V0.5 Adaptive Learning Architecture (Implemented in V0.5)
`RoadmapService` consumes V0.4 services directly without duplicating matching or gap formulas:
- **Role requirements**: `CareerRoleRepository` + `RoleSkillRepository`.
- **Latest validated competencies & provenance**: `CompetencyResolutionService.resolveLatestBySkill(userId)` and `SkillGapService.evaluateRole(role, roleSkills, latestBySkill)` (providing `sourceAttemptId` and `assessedAt` per skill).
- **Assessment-first tasks (`UNKNOWN`)**: Skills with `SkillGapStatus.UNKNOWN` (or when the student has no assessment history) are scheduled as `ASSESS_FIRST` tasks without fabricating weaknesses or treating unknown as zero.
- **Prioritized learning tasks (`NEEDS_IMPROVEMENT`)**: Skills with measured gaps are ordered by `priority DESC` while respecting essential skill prerequisites (e.g., `SQL` / `Statistics` foundations before `Machine Learning`, `HTML/CSS` / `JavaScript` before `REST`, `Python` before `Data Visualization`), and mapped to curated `learning_resources` (plus alternative resources on regeneration when a skill still needs improvement).
- **Maintenance guidance (`REQUIREMENT_MET`)**: Skills already meeting or exceeding `requiredLevel` avoid unnecessary remedial tasks and receive concise `MAINTAIN` / periodic reassessment guidance.
- **Learning lifecycle vs validated competency**: `roadmap_items.status` (`NOT_STARTED`, `IN_PROGRESS`, `READY_FOR_REASSESSMENT`, `NEEDS_FURTHER_LEARNING`, `REQUIREMENT_MET`) tracks study progress only. Completing tutorials or tasks NEVER mutates `student_skill_scores`; only `POST /api/v1/assessments/submit` updates validated competencies.
- **Outdated evidence detection & regeneration**: Comparing the latest `SUBMITTED` assessment timestamp for a role's skills against `roadmaps.evidence_snapshot_at` detects when new assessment evidence is available. Explicit regeneration archives the current `ACTIVE` roadmap into `roadmap_revisions`, preserves historical roadmaps, transfers completion only for demonstrably equivalent tasks (matching `skill_id`, `task_type`, and `resource_id`), and generates a fresh `ACTIVE` roadmap.
- **Deterministic AI Tutoring Prompts**: `LearningPromptService` builds template-generated tutoring prompts from career goal, learning objective, latest score, required proficiency, strengths, weaknesses, and preferred format — with zero external LLM API calls, zero PII (no name/email/college), and zero answer-key leakage.
- **Dashboard Primary Career Goal Selection**: When multiple active roadmaps exist, `DashboardService` selects the most recently generated `ACTIVE` roadmap's career role as `selectedCareerGoal`; if no active roadmap exists, it falls back to the top eligible recommendation (`eligibleForRanking == true`), or `null` when assessment coverage is below 60% for all roles.
- **V1.1 Taxonomy & Prerequisite DAG (`com.evolvia.backend.taxonomy`)**: Adds an additive `Skill → Topic → Subtopic` hierarchy (`skill_topics`, `skill_subtopics`) and an explicit prerequisite DAG (`concept_prerequisites` supporting `SKILL`, `TOPIC`, and `SUBTOPIC` nodes with `REQUIRED` vs `RECOMMENDED` strengths). `PrerequisiteGraphService` enforces DAG acyclicity via 3-color DFS and computes deterministic topological orderings via Kahn's algorithm.
- **V1.2 Granular Assessment Engine (`QuestionSelectionEngine`, `GranularScoringService`, `AssessmentEvidenceProperties`)**: Supports `COMPREHENSIVE`, `ROLE`, `SKILL`, `TOPIC`, and `SUBTOPIC` scopes with `question_group_id` exposure intelligence (unseen first, then least-recently-exposed, topic round-robin, difficulty stratification). Skill competency promotion requires configurable evidence thresholds (`skillMinQuestions=5`, `skillMinTopicCoverageRatio=0.50`, `skillMinDistinctDifficulties=2` for V1.2 curated bank; `TOPIC`/`SUBTOPIC` quizzes record topic/subtopic mastery (`topicMinQuestions=3`, `subtopicMinQuestions=2`) without overwriting broad skill competency or Career Match). Published question immutability is enforced at the database layer via `prevent_published_question_mutation()`.
- **V1.3 Longitudinal Competency Module (`com.evolvia.backend.competency`)**: `MasteryEstimationEngine` (`EVOLVIA_LONGITUDINAL_V1`) tracks `question_group_id` exposure across both `STARTED` and `SUBMITTED` attempts ordered by `(startedAt ASC, attemptId ASC, questionId ASC)` while grading only `SUBMITTED` attempts ordered by `(submittedAt ASC, attemptId ASC)`. Difficulty weights (`0.80/1.00/1.25`) apply only to `proficiencyScore`, separated from unweighted `distinctQuestionGroups` and `effectiveQuestionCount`. Trend classification enforces granularity-specific comparability thresholds (`SKILL: >= 3` groups & `>= 2.40` weight; `TOPIC: >= 2` & `>= 1.60`; `SUBTOPIC: >= 1` & `>= 0.80`), and sample-stddev `consistencyScore` is deferred (`null`) until `>= 3` comparable attempts exist. `CompetencyEvidenceService` updates `student_competency_profiles` & `student_competency_events` idempotently inside `AssessmentService.submitAssessment` (user-level pessimistic lock + `500`-row answer pagination), and `CompetencyBackfillService` runs non-blocking async startup recovery in `25`-user batches. Existing V1.2 Career Match behavior is preserved (`app.competency.career-match-source=LATEST_ELIGIBLE`).
- **V2.0+ Extension Plan**: `learning_resources.topic_identifier` and `prerequisite_note` prepare the catalogue for V2.0 topic-level mastery, targeted fresh assessments, retention testing, and contextual AI mentoring; V3.0+ adds market-aware adaptive learning and emerging skill demand; V4.0+ adds institutional MoUs, verified campus membership, TPO portals, and student-controlled employer/HR job matching.

## Data and operations
Flyway owns schema; Hibernate ddl-auto=validate. Assessment submission locks attempt, checks ownership/status, saves answers and scores in one transaction. Dashboard reads latest submitted attempt and latest saved roadmap. Use UTC timestamps. Global exception handler returns documented errors. Local ports: UI 5173, API 8080, DB 5432. Production: static frontend + HTTPS Spring Boot service + private managed PostgreSQL; provider selection pending. Configure secrets via host environment.

## Testing
Unit tests for scoring, gaps and ordering; PostgreSQL integration tests for migrations, constraints and submission; security tests for ownership and invalid tokens; browser tests for full student flow. Test empty profiles, no evidence, repeated submission and all skills met. Run backend Maven verify and frontend build/tests before release.
