# Incremental release roadmap
Each release must work within its scope; retain prior stable tags and regression tests. Dates are targets, not guarantees.

| Release | Target | Added scope | Release gate |
|---|---|---|---|
| v0.1.0 | Day 1 | Foundation, database, health UI | DB, backend, frontend connected; builds pass |
| v0.2.0 | Day 2 | Auth and profile | Register/login/profile persistence; access tests |
| v0.3.0 | Day 3 | Assessment | Server scoring and saved attempts; no answer leakage |
| v0.4.0 | Day 4 | Career ranking and gaps | Deterministic tested scoring; explainable results |
| v0.5.0 | Day 5 | Roadmap and dashboard | Complete student journey |
| v0.9.0 | Day 6 | Integration and deployment | Regression tests, HTTPS, smoke test |
| v1.0.0 | Day 7 | Stable presentation MVP | Two distinct demo profiles; all SRS gates pass |
| v2.0.0 | Weeks 2–3 | Digital twin, progress, reassessment, adaptive roadmap, contextual mentor | Skill history and plan update verified; AI evaluation |
| v3.0.0 | Weeks 4–5 | What-if simulation, permitted market data, GitHub evidence, practical assessments | Traceable evidence and simulation assumptions |
| v4.0.0 | Weeks 6–7 | Resume, mock interviews, readiness, TPO and admin | Role isolation, aggregate privacy, end-to-end tests |
| v5.0.0 | Weeks 8–9+ | Multi-college isolation, CI/CD, monitoring, backups, privacy, load and security testing | Restore drill, security review, performance and institutional pilot acceptance |

Future features are excluded from earlier versions. Production readiness depends on measured quality and pilot feedback, not elapsed time.
