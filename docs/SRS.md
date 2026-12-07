# Evolvia – CareerTwin AI | SRS
Status: V1.3.0 Local Release Candidate (`release/v1.3.0`; production on `v1.2.0`); domain-independent architecture with primary commercial focus on college placements, off-campus placements, and student employability.

## Purpose and USP
Engineering students need actionable, individualized guidance connecting their current competencies to career requirements. Evolvia is an adaptive, mastery-driven Career Digital Twin platform that continuously guides each student toward their individual career goal. Core philosophy: *Same career. Different students. Different journeys. Continuous evolution.* The long-term learning cycle is: `Understand -> Assess -> Analyze -> Personalize -> Learn -> Reassess -> Adapt -> Advance -> Repeat`. Market uniqueness is not yet validated.

## Users and scope
- **Implemented (V0.1–V1.2)**: Independent student registration, student profiling, 160-MCQ curated bank across 10 skills / 40 topics / 120 subtopics (with 39 prerequisite edges), granular assessments (`COMPREHENSIVE`, `ROLE`, `SKILL`, `TOPIC`, `SUBTOPIC`) with immutable question versioning (`V10`–`V12`) and `question_group_id` exposure intelligence, heuristic evidence thresholds (`MEASURED`, `INSUFFICIENT_EVIDENCE`, `UNKNOWN`) where narrow `TOPIC`/`SUBTOPIC` quizzes never overwrite broad skill competency, deterministic career recommendations & skill-gap intelligence across 3 roles (`Full Stack Developer`, `AI/ML Engineer`, `Data Analyst`), personalized learning roadmaps, curated 32-resource catalogue, template-generated AI tutoring prompts, continuous skill-level reassessment & regeneration loop, and integrated dashboard.
- **Explicit V1.2 Scope Limitations & Disclosures**:
  - The 160-question bank has undergone automated structural validation (`0` structural defects) but not independent human technical peer review.
  - `72` subtopics currently have only one question (`INSUFFICIENT_EVIDENCE` under `subtopicMinQuestions = 2`) and `6` subtopics have no questions.
  - Evidence thresholds (`skillMinQuestions = 5`, `skillMinTopicCoverageRatio = 0.50`, `skillMinDistinctDifficulties = 2`, `topicMinQuestions = 3`, `subtopicMinQuestions = 2`) are heuristic and do not establish mastery; V1.2 does not implement longitudinal mastery tracking.
  - Current infrastructure remains INR 0 free-tier (Render Free 512 MB, Cloudflare Pages, Neon Free) with cold-start spin-down limitations; local Docker memory measurements are not production capacity guarantees.
  - Backend-first deployment is required for V1.2 (V1.2 frontend is incompatible with V1.1 backend); production V1.2 release used a user-authorized V1.2-specific backup waiver.
- **Future Planned Scope (V2.0–V5.0, NOT implemented in V0.5)**:
  - *V2.0*: Topic-level mastery, targeted fresh assessments, retention testing, contextual AI mentor, and adaptive topic-level learning.
  - *V3.0*: Job market intelligence, emerging skill demand, market-aware adaptive learning, what-if career simulation, and practical/GitHub evidence.
  - *V4.0–V5.0*: MoU-based institutional partnerships, verified college and university membership, institution-scoped TPO access, employer and HR accounts, job and internship listings, competency-based job matching, and student-controlled recruitment visibility.

## Functional requirements
| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR01 | Register, login, logout | Unique email; hashed password; protected APIs reject invalid tokens; logout clears client session |
| FR02 | Create/update profile | Education, interests and goals persist after reload |
| FR03 | Take technical assessment | Server selects questions, validates answers and calculates per-skill scores; no answer keys sent to client |
| FR04 | Recommend careers | Rank all three roles from measured skills; explain scores and show interest preference separately |
| FR05 | Identify gaps | Show required level, measured level and missing evidence for each skill |
| FR06 | Generate personalized roadmap | Explicit career target selection (not forced to top recommendation); prioritized tasks, curated resources, and template-generated AI tutoring prompts based on latest validated competencies, unknown skills, weekly hours, and preferred format; track task lifecycle separately from validated competencies; support reassessment and regeneration |
| FR07 | Integrated dashboard | Show actual profile, selected career goal, latest assessment, validated competencies, career matches, coverage, active roadmap, learning progress, next recommended action, and outdated-roadmap notice; useful empty states |

## Non-functional requirements
- Security: BCrypt password hashing, short-lived signed JWT, ownership checks, restricted CORS, HTTPS in deployment, no secrets in Git.
- Privacy: collect minimal data; no external AI sharing in V1; use synthetic demo accounts.
- Reliability: transactional assessment submission; consistent errors; migrations and backups.
- Usability: responsive UI, keyboard-accessible controls, loading/error/empty states.
- Performance target: ordinary API requests p95 under 500 ms in a documented local test with 10 concurrent users; measure rather than assume.
- Maintainability: modular monolith, typed DTOs, automated tests, reproducible setup.

## Student journey
Register → profile → assessment → career ranking → choose career target → skill gaps → generate personalized roadmap → study resources & copy AI learning prompts → complete tasks → reassess → detect outdated roadmap → regenerate roadmap → dashboard. Returning users retrieve saved results and roadmap history.

## Release acceptance
Two students with different assessment results receive demonstrably different recommendations. All FRs pass end-to-end tests; invalid inputs and unauthorized access are rejected; deployed frontend and backend communicate with persistent PostgreSQL. No placeholder business results or dead buttons. V1 uses deterministic scoring, not trained AI or a hiring probability.
