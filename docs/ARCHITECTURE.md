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
`com.evolvia.backend`: `auth`, `user`, `profile`, `assessment`, `career`, `skillgap` (V0.4), `roadmap` (V0.5), `dashboard` (V0.5), `config`, `common`. Within features use controller/service/repository/entity/dto as needed. Controllers validate DTOs; services enforce rules and transaction boundaries; repositories query data. Never return entities directly. Cross-feature access via services/repositories without circular dependencies.
Frontend: `src/features/{auth,profile,assessment,career,roadmap,dashboard}`, `components`, `pages`, `services`, `types`. Central API client handles errors and authentication. Do not duplicate scoring in UI. Recharts renders skill-wise assessment scores on the results page.

## Security
Public: `GET /actuator/health`, `POST /api/v1/auth/register`, `POST /api/v1/auth/login`. Other APIs require valid JWT; derive user ID and role from verified `AuthenticatedUser` principal, not request body. BCrypt passwords (strength 12), signed HS256 JWT (`jjwt` 0.12.6) with at least 256-bit random secret from `JWT_SECRET`, issuer (`evolvia-api`) and expiry validation, 30-minute lifetime. Public registration assigns `STUDENT` only and rejects privileged role attempts with `403`. Keep access token in memory for V1; refresh page requires login again. Logout clears token; token remains valid until expiry (documented limitation). No refresh tokens in V1. CORS exact configured origins; bearer-only API, no cookie authentication. Restrict actuator exposure to health, hide details. Do not log credentials or tokens.

## Intelligence algorithm v1
Each skill score = 100 × correct answers / questions for that skill in latest submitted attempt. Missing evidence is unknown, not a measured zero. For each role, weights sum to 100 and required levels are positive. Contribution = weight × min(score / requiredLevel, 1); unknown contributes zero provisionally and is explicitly flagged. Match = sum of contributions, rounded only for display. Coverage = sum of weights of measured skills. Gap = max(requiredLevel − score, 0) for measured skills; unknown gaps remain null. Priority = weight × gap / requiredLevel; unknown skills get an assessment-first task before learning priorities. Sort by priority descending, tie by skill ID. Rank roles by match descending, tie by role ID. Display interest alignment separately; do not claim predictive validity. Roadmap uses curated resources for gaps and assessment-first tasks for unknowns; no invented links.

### V0.4 Latest-Score-Per-Skill Retrieval Strategy
Because students can take role-focused assessments (30–36 MCQs covering a subset of skills) as well as comprehensive assessments (60 MCQs covering all 10 skills), V0.4 must retrieve the **latest measured score per `skill_id`** across all `SUBMITTED` attempts for `user_id` (ordered by `submitted_at DESC`, selecting the newest `student_skill_scores` row per skill), rather than reading only the single most recent attempt:
- **Measured `0.00` (`evidenceStatus = MEASURED`)**: A `student_skill_scores` row exists for `(attempt_id, skill_id)` in a `SUBMITTED` attempt, meaning the student was tested on that skill and scored `0.00`. `gap = requiredLevel - 0 = requiredLevel`.
- **Unassessed (`evidenceStatus = UNKNOWN`)**: No `student_skill_scores` row exists for `skill_id` in any `SUBMITTED` attempt for that student. `score = null`, `gap = null`, `priority = null`, and the skill triggers an assessment-first task in V0.5 roadmaps rather than being misclassified as a zero.

## Data and operations
Flyway owns schema; Hibernate ddl-auto=validate. Assessment submission locks attempt, checks ownership/status, saves answers and scores in one transaction. Dashboard reads latest submitted attempt and latest saved roadmap. Use UTC timestamps. Global exception handler returns documented errors. Local ports: UI 5173, API 8080, DB 5432. Production: static frontend + HTTPS Spring Boot service + private managed PostgreSQL; provider selection pending. Configure secrets via host environment.

## Testing
Unit tests for scoring, gaps and ordering; PostgreSQL integration tests for migrations, constraints and submission; security tests for ownership and invalid tokens; browser tests for full student flow. Test empty profiles, no evidence, repeated submission and all skills met. Run backend Maven verify and frontend build/tests before release.
