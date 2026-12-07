# Incremental release roadmap
Each release must work within its scope; retain prior stable tags and regression tests. Dates are targets, not guarantees.

| Release | Target | Added scope | Release gate |
|---|---|---|---|
| v0.1.0 | Day 1 | Foundation, database, health UI | DB, backend, frontend connected; builds pass |
| v0.2.0 | Day 2 | Auth and profile | Register/login/profile persistence; access tests |
| v0.3.0 | Day 3 | Assessment | Server scoring and saved attempts; no answer leakage |
| v0.4.0 | Day 4 | Career ranking and gaps | Deterministic tested scoring; explainable results |
| v0.5.0 | Day 5 | Personalized Learning Roadmap & Integrated Dashboard | Competency-driven roadmaps, curated resources, template AI prompts, task lifecycle, reassessment & regeneration loop, integrated dashboard |
| v0.9.0 | Day 6 | Production readiness & INR 0 deployment prep | Refresh-token auth, rate limiting, Dockerfiles, CI, backup/restore, 512 MB test |
| v1.0.0 | Day 7 | Stable presentation MVP | Two distinct demo profiles; all SRS gates pass |
| v1.1.0 | Released | Skill → Topic → Subtopic taxonomy (40 topics, 120 subtopics), prerequisite DAG (39 edges), Skill Explorer UI | Flyway `V7`–`V9`, `66/66` backend & `11/11` frontend tests, production UAT |
| v1.2.0 | Released | Granular Assessment Engine (`COMPREHENSIVE`, `ROLE`, `SKILL`, `TOPIC`, `SUBTOPIC`), 160-MCQ bank, question versioning & immutability, heuristic evidence thresholds (`MEASURED` / `INSUFFICIENT_EVIDENCE` / `UNKNOWN`), exposure intelligence | Flyway `V10`–`V12`, `76/76` backend & `15/15` frontend tests, backend-first rollout, live smoke tests & UAT |
| v1.3.0 | Local Release Candidate | Individual Mastery Tracking (`EVOLVIA_LONGITUDINAL_V1`), exposure- & difficulty-weighted recency aggregation, repeated-question saturation, explainable trends, Competency Dashboard (`/competencies`), CI/CD Docker 512 MiB smoke | Flyway `V13`, `86/86` backend & `18/18` frontend tests, 512 MiB Docker & Playwright E2E |
| v2.0.0 | Weeks 2–3 | Digital twin, continuous mastery-driven learning, topic-level assessment & retention testing, adaptive roadmap, contextual mentor | Skill history and plan update verified; AI evaluation |
| v3.0.0 | Weeks 4–5 | What-if simulation, job market intelligence & emerging skill demand, market-aware adaptive learning, GitHub evidence, practical assessments | Traceable evidence and simulation assumptions |
| v4.0.0 | Weeks 6–7 | MoU-based institutional partnerships, verified college/university membership, institution-scoped TPO access, employer/HR accounts, job/internship listings, competency-based job matching, student-controlled recruitment visibility | Role isolation, aggregate privacy, end-to-end tests |
| v5.0.0 | Weeks 8–9+ | Multi-college isolation, CI/CD, monitoring, backups, privacy, load and security testing | Restore drill, security review, performance and institutional pilot acceptance |

Future features are excluded from earlier versions. Production readiness depends on measured quality and pilot feedback, not elapsed time.
