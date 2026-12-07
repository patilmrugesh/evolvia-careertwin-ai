# Evolvia – CareerTwin AI

**Evolvia – CareerTwin AI** is a cloud-deployed career intelligence platform for engineering students (*Same career. Different students. Different journeys. Continuous evolution.*).  
**Current Release:** **`v1.2.0`** (Production) · **`release/v1.3.0`** (Local Release Candidate — Individual Mastery Tracking & CI/CD Enhancement).

## Live Application
- **Frontend (Cloudflare Pages + Same-Origin Proxy)**: https://evolvia-careertwin-ai.pages.dev
- **Backend API (Render Free 512 MB Docker)**: https://evolvia-backend-wejf.onrender.com
- **Database**: Neon PostgreSQL 16 (Flyway-managed `V0_1`–`V9`)

> **Cold-start note**: Render's free tier spins down after 15 minutes of inactivity (`30–50s` wake-up) and Neon scales to zero after 5 minutes (`1–3s` wake-up). The UI displays a friendly waking-up message and performs bounded retries on safe `GET` reads without clearing your session or assessment answers.

## Project Overview & USP
Engineering students often receive generic career advice disconnected from their actual technical competencies. Evolvia turns structured student profiles and **server-graded technical assessments** into **explainable career-role matches, skill-gap analyses, prioritized learning roadmaps, and deterministic AI tutoring prompts**—forming the V1.0 foundation of an evolving **Career Digital Twin**.

> **Intelligence Honesty & V1.2 Disclosures**: V1.2 uses **deterministic, rule-based scoring** (`100 × correct / total`), heuristic evidence thresholds (`MEASURED`, `INSUFFICIENT_EVIDENCE`, `UNKNOWN` — not longitudinal mastery tracking), and template-based 7-step AI tutoring prompts (not a trained ML model or external LLM API). The 160-question bank passed automated structural validation (`72` subtopics have 1 question; `6` have 0 questions) without independent human peer review. Hosting remains INR 0 free-tier with cold-start limitations; local Docker memory measurements are not production capacity guarantees; V1.2 requires backend-first deployment.

## Implemented Features (V1.1.0)
- **Skill → Topic → Subtopic Taxonomy & Prerequisite DAG (`V1.1.0`)**: 40 topics and 120 subtopics across all 10 skills with explicit learning objectives, 39 `REQUIRED`/`RECOMMENDED` prerequisite edges validated as an acyclic DAG (`PrerequisiteGraphService`), read-only `/api/v1/skills` & `/api/v1/taxonomy/*` endpoints, and **Skill Explorer** (`/skills`, `/skills/:skillId`) distinguishing `MEASURED` skill scores from `UNKNOWN` topic/subtopic mastery and separating 18 focused topic resources from 14 broad skill-level references.
- **Authentication & Session Security**: Email/password registration (`STUDENT` role enforced), BCrypt-12 hashing, short-lived in-memory JWTs (`900s`), `HttpOnly` `SameSite=Lax` `Secure` refresh cookies (`evolvia_refresh`) with single-use rotation and family-wide reuse detection, anti-CSRF header/Origin/`Sec-Fetch-Site` checks, cross-tab sync (`BroadcastChannel` + `navigator.locks`), and layered rate limiting (`IP` + `SHA-256(email)` + global auth burst).
- **Student Onboarding & Profile**: 3-step academic onboarding (college, branch, year, interests, self-reported skills, career goals) and profile editing.
- **Technical Skill Assessments**: 60-MCQ curated bank across 10 technical skills (`Java`, `JavaScript`, `HTML/CSS`, `REST`, `SQL`, `Python`, `Statistics`, `Machine Learning`, `Data Visualization`, `Git`) with server-side grading, zero answer-key leakage before submission, post-submit explanations, reassessment, and full attempt history.
- **Career Intelligence & Skill Gaps**: Deterministic match ranking across 3 roles (`Full Stack Developer`, `AI/ML Engineer`, `Data Analyst`), 60% coverage threshold, `UNKNOWN` vs `MEASURED` distinction, and per-skill gap/priority breakdown.
- **Personalized Learning Roadmaps & Dashboard**: Weekly pacing (`weeklyHours`), format preference (`INTERACTIVE`, `DOCUMENTATION`, `TUTORIAL`, `VIDEO`, `EXERCISE`), 32 curated resources, task progress lifecycle, copyable zero-PII AI tutoring prompts, outdated-evidence detection, roadmap regeneration/archival, and integrated Career Digital Twin dashboard.

## Production Architecture & Technology Stack
- **Frontend**: React 19, TypeScript, Vite 8, Tailwind CSS v4, React Router, Recharts, deployed on **Cloudflare Pages** with **Pages Functions** (`/api/*`, `/actuator/health`) for 1st-party same-origin cookies.
- **Backend**: Java 21 LTS, Spring Boot 3.5.16, Spring Security, Spring Data JPA, Flyway, JJWT `0.12.6`, Maven, packaged in a 512 MB-tuned Docker container on **Render Free**.
- **Database**: Neon PostgreSQL 16 (`pgjdbc 42.7.15`) on **Neon Free** (Flyway `V0_1`–`V12`: `10` skills, `40` topics, `120` subtopics, `39` prerequisite edges, `3` roles, `160` published questions, `32` learning resources).

## Local Development & Docker Fallback
### Prerequisites
Java 21 LTS, Node.js LTS & npm, Git, Docker & Docker Compose.

### Option A: Local Dev Servers (Postgres in Docker)
```sh
cp .env.example .env
# Edit .env and set POSTGRES_PASSWORD, DB_PASSWORD (same value), and JWT_SECRET (openssl rand -base64 32).
docker compose up -d postgres
docker compose ps
```
Backend (ensure `JAVA_HOME` points to Java 21; `scripts/dev-backend.sh` also checks that port `8080` is free before starting):
```sh
bash scripts/dev-backend.sh
```
Frontend (in a second terminal):
```sh
set -a && . ./.env && set +a
cd frontend && npm install && npm run dev
# Open http://localhost:5173
```

### Option B: Fullstack Docker Presentation Fallback (Zero-Internet Core Flow)
```sh
cp .env.example .env
# Fill POSTGRES_PASSWORD, DB_PASSWORD, JWT_SECRET
docker compose --profile fullstack up --build -d
# Frontend: http://localhost:3000 | Backend: http://localhost:8080 | DB: 5432
```

## Automated Tests & Verification
- **Backend (`cd backend && ./mvnw verify -Dspring.profiles.active=test`)**: **66/66 passing** (0 failures, 0 errors, 0 skipped), including V1.0 unit/integration/security tests, `PrerequisiteGraphServiceTest` (5), `TaxonomyControllerTest` (5), and Testcontainers PostgreSQL 16 `TaxonomyMigrationAndIntegrityTest` (3).
- **Frontend (`cd frontend && npm test && npm run lint && npm run build`)**: **11/11** unit tests passing (`4` cold-start/timeout + `6` Skill Explorer + `1` abort-timeout), `oxlint` **0 warnings/errors**, `tsc -b && vite build` clean.
- **Live Browser E2E**: Verified via Playwright Chromium against `https://evolvia-careertwin-ai.pages.dev` across desktop (`1280px`), tablet (`768px`), and mobile (`360px`, `390px`) viewports.

## Security Controls & Known Limitations
- **Controls**: HTTPS everywhere, HSTS, strict CSP (`default-src 'self'; frame-ancestors 'none'`), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, exact CORS origins, `HttpOnly`/`Secure`/`SameSite=Lax` refresh cookies, `native` `RemoteIpValve`, proxy forwarding-header stripping, and bounded in-memory rate limiting.
- **Remaining Advisories**: `npm audit --omit=dev` reports **0** vulnerabilities. Backend retains 2 unreachable `spring-webmvc 6.2.19` advisories (SSE view fragments / `XsltView`, unused in JSON `@RestController` API) and `log4j-api 2.24.3` (`MapMessage`, unused). See [docs/SECURITY.md](file:///Volumes/study/Projects/evolvia/docs/SECURITY.md).
- **Limitations**: Designed for academic/MVP presentation on **INR 0 free-tier hosting** (not enterprise-scale): single-instance in-memory rate-limit counters, Render 15-min / Neon 5-min idle sleep, and 15-min stateless access JWT lifetime after logout.

## Future Roadmap (V1.1–V5.0)
- **V1.1–V2.0**: Longitudinal skill-history tracking, reassessment delta analytics, adaptive topic-level recommendations, and contextual AI mentor.
- **V3.0**: What-if career simulation, GitHub evidence ingestion, and practical coding assessments.
- **V4.0–V5.0**: Resume parsing, mock interviews, TPO/Admin institutional portals, distributed Redis rate limiting, and multi-college isolation.

## Documentation
See [docs/SRS.md](file:///Volumes/study/Projects/evolvia/docs/SRS.md), [docs/ARCHITECTURE.md](file:///Volumes/study/Projects/evolvia/docs/ARCHITECTURE.md), [docs/DATABASE.md](file:///Volumes/study/Projects/evolvia/docs/DATABASE.md), [docs/API.md](file:///Volumes/study/Projects/evolvia/docs/API.md), [docs/ROADMAP.md](file:///Volumes/study/Projects/evolvia/docs/ROADMAP.md), [docs/DEPLOYMENT.md](file:///Volumes/study/Projects/evolvia/docs/DEPLOYMENT.md), [docs/SECURITY.md](file:///Volumes/study/Projects/evolvia/docs/SECURITY.md), [docs/TESTING.md](file:///Volumes/study/Projects/evolvia/docs/TESTING.md), [docs/OPERATIONS.md](file:///Volumes/study/Projects/evolvia/docs/OPERATIONS.md), [docs/TASKS.md](file:///Volumes/study/Projects/evolvia/docs/TASKS.md), and [AGENTS.md](file:///Volumes/study/Projects/evolvia/AGENTS.md).
