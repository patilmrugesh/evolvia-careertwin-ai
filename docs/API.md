# REST API contract (proposed V1)
Base `/api/v1`; JSON; UUID strings; ISO-8601 UTC timestamps. Protected routes require `Authorization: Bearer <token>`. User identity always derived from token. Health is `/actuator/health` outside versioned API.

| Method and path | Request | Success response |
|---|---|---|
| GET /actuator/health | none; public | 200 {status:"UP"}; 503 if down |
| POST /auth/register | {email,password} (optional role rejected if != STUDENT) | 201 {id,email,role} |
| POST /auth/login | {email,password} | 200 {accessToken,tokenType:"Bearer",expiresIn:900,email} + Set-Cookie HttpOnly evolvia_refresh |
| POST /auth/refresh | HttpOnly evolvia_refresh cookie | 200 {accessToken,tokenType:"Bearer",expiresIn:900,email} + rotated Set-Cookie (401 on reuse/expiry) |
| POST /auth/logout | HttpOnly evolvia_refresh cookie | 204 No Content + clears cookie and revokes token family |
| GET /profile | none | 200 profile; 404 if absent |
| PUT /profile | {fullName,college,branch,academicYear,interests:[string],selfReportedSkills:[string],goals} | 200 profile |
| GET /careers | none | 200 [{id,name,description,questionCount,skills:[{skillId,skillName,category,weight,requiredLevel}]}] |
| POST /assessments/start | {roleId?: UUID} | 201 {attemptId,roleId,roleName,status,startedAt,questions:[{id,skillId,skillName,difficulty,prompt,options:[{id,text}]}]} |
| GET /assessments | none | 200 [{attemptId,roleId,roleName,status,startedAt,submittedAt,totalQuestions,correctCount,overallScore,skillScores:[{skillId,skillName,score,questionCount}]}] |
| GET /assessments/{attemptId} | none | 200 assigned questions (if STARTED, no keys) |
| POST /assessments/submit | {attemptId,answers:[{questionId,optionId?:string}]} | 200 results {attemptId,roleId,roleName,status,startedAt,submittedAt,totalQuestions,correctCount,unansweredCount,overallScore,skillScores:[{skillId,skillName,score,questionCount}],questionReviews:[...]} |
| GET /assessments/{attemptId}/results | none | 200 submitted results (409 if STARTED) |
| GET /recommendations | none | 200 {minimumCoverageThreshold,rankingBasis,hasAnyMeasuredSkills,recommendations:[{roleId,roleName,description,measuredMatch,assessmentCoverage,coverageAdjustedScore,eligibleForRanking,rank,evidenceStatus,measuredSkillCount,requiredSkillCount,interestAligned,strengths,improvementAreas,unassessedSkills,summary}]} |
| GET /skill-gaps/{roleId} | none | 200 {roleId,roleName,description,measuredMatch,assessmentCoverage,evidenceStatus,measuredSkillCount,requiredSkillCount,requirementMetCount,needsImprovementCount,unassessedCount,skills:[{skillId,skillName,category,requiredLevel,measuredScore,weight,status,gap,priority,sourceAttemptId,assessedAt,recommendationNote}]} |
| POST /roadmaps | {roleId, weeklyHours?:1-80, preferredFormat?:string} | 201 roadmap detail {id,roleId,roleName,roleDescription,status,generationBasis,totalTasks,completedTasks,completionPercent,weeklyHours,preferredFormat,generatedAt,evidenceSnapshotAt,outdatedEvidence,latestEvidenceAt,reassessmentGuidance,timelineDisclaimer,items:[...]} |
| GET /roadmaps | none | 200 [roadmap summary] newest first |
| GET /roadmaps/{id} | none | 200 roadmap detail (404 if missing or other user's) |
| PATCH /roadmaps/{id}/items/{itemId} | {status, notes?:string} | 200 updated roadmap item (409 if roadmap ARCHIVED) |
| GET /roadmaps/{id}/prompts/{skillId} | none | 200 {roadmapId,skillId,skillName,roleName,measuredScore,requiredLevel,preferredFormat,prompt,disclaimer} |
| POST /roadmaps/{id}/regenerate | none | 201 new ACTIVE roadmap detail (archives previous via roadmap_revisions) |
| GET /dashboard | none | 200 {profile,latestAssessment,validatedCompetencies,recommendations,selectedCareerGoal,activeRoadmap,currentLearningObjective,nextRecommendedAction} |

All routes except health/register/login protected. Profile response = `{userId,fullName,college,branch,academicYear,interests,selfReportedSkills,goals,createdAt,updatedAt}`. Roadmap = {id,roleId,attemptId,createdAt,items:[{id,skillId,position,task,resourceUrl}]}. Dashboard uses null for absent profile/assessment/roadmap and [] for unavailable recommendations. Unknown skill score/gap/priority null; evidenceStatus UNKNOWN or MEASURED. Interest alignment compares normalized role names with profile interests; not part of technical score. No assessment answer keys in any response.

## Validation and errors
Email valid and <=254 chars, password 12–72 UTF-8 bytes (BCrypt), fullName 1–100, college 1–200, branch 1–120, academicYear 1–6, goals 1–2000, interests <=15 strings of 1–100 chars, selfReportedSkills <=25 strings of 1–100 chars. Reject duplicate/missing/unassigned question IDs and invalid options. Require profile before assessment; students without assessment history may generate an assessment-first roadmap (`ASSESS_FIRST` tasks), while recommendations and skill-gaps return an insufficient-evidence response when no assessments have been submitted. 400 invalid request; 401 missing/invalid token or credentials; 403 forbidden action (including privileged role assignment on register); 404 missing or other user's resource; 409 duplicate email, already submitted attempt or unmet prerequisite; 500 unexpected error. Standard body: {status:400,code:"VALIDATION_ERROR",message:"Invalid input",fieldErrors:{email:"Invalid email"}}. Do not expose stack traces. Logout is client-side in V1. API contract changes require documentation and coordinated frontend updates.

## V1.1 Taxonomy & Prerequisite DAG Endpoints (STUDENT role)
- `GET /api/v1/skills` -> `SkillSummaryResponse[]` (all 10 skills with topic/subtopic/question/resource counts, skill-level `evidenceStatus`/`score`, and skill prerequisites).
- `GET /api/v1/skills/{skillId}/taxonomy` -> `SkillTaxonomyResponse` (skill competency, prerequisites, topologically ordered `topics` with `subtopics`, `masteryStatus: "UNKNOWN"`, topic resources, and `skillLevelResources` where `topicId` is `null`; `404 SKILL_NOT_FOUND` if missing).
- `GET /api/v1/taxonomy/topics/{topicId}` -> `TopicDetailResponse` (topic metadata, `learningObjective`, `prerequisites`, reverse `unlocks`, ordered `subtopics`, and topic resources; `404 TOPIC_NOT_FOUND` if missing).
- `GET /api/v1/taxonomy/subtopics/{subtopicId}` -> `SubtopicDetailResponse` (subtopic metadata, `learningObjective`, `prerequisites`, reverse `unlocks`, and subtopic/topic resources; `404 SUBTOPIC_NOT_FOUND` if missing).
- `GET /api/v1/taxonomy/careers/{roleId}` -> `CareerTaxonomyResponse` (role skills ordered topologically by `REQUIRED` prerequisites + role weight tie-breaker, with skill competency and topic summaries; `404 CAREER_ROLE_NOT_FOUND` if missing).

## V1.2 Granular Assessment Endpoints
- `GET /api/v1/assessments/coverage?scopeType={COMPREHENSIVE|ROLE|SKILL|TOPIC|SUBTOPIC}&scopeId={uuid}` -> `AssessmentCoverageResponse` (available questions, `easyCount`/`mediumCount`/`hardCount`, `coveredTopics`/`totalTopics`, `minimumRecommendedForMeasured`, `canStart`).
- `POST /api/v1/assessments/start` -> `AssessmentAttemptResponse` (supports legacy `{ roleId }` or granular `{ scopeType, scopeId, questionCount }`; rejects conflicting `roleId` and `scopeType`/`scopeId` with `400 VALIDATION_ERROR`; includes `scopeType`, `scopeId`, `scopeLabel`, `requestedQuestionCount`, `availableQuestionCount`, `coverageNotice`).
- `POST /api/v1/assessments/submit` & `GET /api/v1/assessments/{attemptId}/results` -> `AssessmentResultResponse` (includes `evidenceStatus` on `skillScores` plus granular `topicScores` and `subtopicScores`).
- `GET /actuator/info` -> public non-sensitive build/version metadata (`app.name`, `app.version`; `management.info.env.enabled=false`).

## V1.3 Longitudinal Competency Endpoints (`/api/v1/competencies`, `STUDENT` role)
- `GET /api/v1/competencies/overview` -> `CompetencyOverviewResponse` (all 10 skills with longitudinal proficiency, evidence status, band, trend, and 10 most recent explanations).
- `GET /api/v1/competencies/skills/{skillId}` -> `CompetencyDetailResponse` (skill profile, child topic profiles, and recent events; `404` if missing).
- `GET /api/v1/competencies/topics/{topicId}` -> `CompetencyDetailResponse` (topic profile, child subtopic profiles, and recent events).
- `GET /api/v1/competencies/subtopics/{subtopicId}` -> `CompetencyDetailResponse` (subtopic profile and recent events).
- `GET /api/v1/competencies/events?granularity={SKILL|TOPIC|SUBTOPIC}&page=0&size=20` -> `CompetencyEventPageResponse` (paginated student-owned explanations; max `size=50`).
