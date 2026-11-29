# Evolvia – CareerTwin AI | SRS
Status: proposed baseline; V1.0 presentation release in seven days.

## Purpose and USP
Engineering students need actionable guidance connecting current competencies to career requirements. Evolvia turns assessment evidence into explainable career matches, skill gaps and learning plans. The long-term USP is an evolving Career Digital Twin with reassessment and what-if career simulation. Market uniqueness is not yet validated.

## Users and scope
V1 supports students only. Supported roles: Full Stack Developer, AI/ML Engineer, Data Analyst. TPO and Admin portals, AI mentor, live market data, simulation, resume analysis and interviews are deferred.

## Functional requirements
| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR01 | Register, login, logout | Unique email; hashed password; protected APIs reject invalid tokens; logout clears client session |
| FR02 | Create/update profile | Education, interests and goals persist after reload |
| FR03 | Take technical assessment | Server selects questions, validates answers and calculates per-skill scores; no answer keys sent to client |
| FR04 | Recommend careers | Rank all three roles from measured skills; explain scores and show interest preference separately |
| FR05 | Identify gaps | Show required level, measured level and missing evidence for each skill |
| FR06 | Generate roadmap | Prioritized tasks and curated resources for selected role; persist plan |
| FR07 | Dashboard | Show actual profile, latest assessment, matches and saved roadmap; useful empty states |

## Non-functional requirements
- Security: BCrypt password hashing, short-lived signed JWT, ownership checks, restricted CORS, HTTPS in deployment, no secrets in Git.
- Privacy: collect minimal data; no external AI sharing in V1; use synthetic demo accounts.
- Reliability: transactional assessment submission; consistent errors; migrations and backups.
- Usability: responsive UI, keyboard-accessible controls, loading/error/empty states.
- Performance target: ordinary API requests p95 under 500 ms in a documented local test with 10 concurrent users; measure rather than assume.
- Maintainability: modular monolith, typed DTOs, automated tests, reproducible setup.

## Student journey
Register → profile → assessment → career ranking → choose role → gaps → generate roadmap → dashboard. Returning users retrieve saved results.

## Release acceptance
Two students with different assessment results receive demonstrably different recommendations. All FRs pass end-to-end tests; invalid inputs and unauthorized access are rejected; deployed frontend and backend communicate with persistent PostgreSQL. No placeholder business results or dead buttons. V1 uses deterministic scoring, not trained AI or a hiring probability.
