# REST API contract (proposed V1)
Base `/api/v1`; JSON; UUID strings; ISO-8601 UTC timestamps. Protected routes require `Authorization: Bearer <token>`. User identity always derived from token. Health is `/actuator/health` outside versioned API.

| Method and path | Request | Success response |
|---|---|---|
| GET /actuator/health | none; public | 200 {status:"UP"}; 503 if down |
| POST /auth/register | {email,password} | 201 {id,email} |
| POST /auth/login | {email,password} | 200 {accessToken,tokenType:"Bearer",expiresIn:1800} |
| GET /profile | none | 200 profile; 404 if absent |
| PUT /profile | {displayName,education,interests:[string],goals} | 200 profile |
| GET /careers | none | 200 [{id,name,description}] |
| POST /assessments/start | {} | 201 {attemptId,questions:[{id,skillId,prompt,options:[{id,text}]}]} |
| POST /assessments/submit | {attemptId,answers:[{questionId,optionId}]} | 200 {attemptId,skillScores:[{skillId,score,questionCount}]} |
| GET /recommendations | none | 200 [{roleId,roleName,matchScore,coverage,interestAligned}] |
| GET /skill-gaps/{roleId} | none | 200 [{skillId,skillName,requiredLevel,score,gap,priority,evidenceStatus}] |
| POST /roadmaps | {roleId} | 201 roadmap |
| GET /roadmaps | none | 200 [roadmap] newest first |
| GET /dashboard | none | 200 {profile,latestAssessment,recommendations,latestRoadmap} |

All routes except health/register/login protected. Profile response matches PUT plus userId and updatedAt. Roadmap = {id,roleId,attemptId,createdAt,items:[{id,skillId,position,task,resourceUrl}]}. Dashboard uses null for absent profile/assessment/roadmap and [] for unavailable recommendations. Unknown skill score/gap/priority null; evidenceStatus UNKNOWN or MEASURED. Interest alignment compares normalized role names with profile interests; not part of technical score. No assessment answer keys in any response.

## Validation and errors
Email valid and <=254 chars, password 12–72 UTF-8 bytes (BCrypt), displayName 1–100, education <=200, goals <=2000, interests <=10 strings of <=100 chars. Reject duplicate/missing/unassigned question IDs and invalid options. Require profile before assessment and submitted attempt before recommendations/gaps/roadmap. 400 invalid request; 401 missing/invalid token or credentials; 403 forbidden action; 404 missing or other user's resource; 409 duplicate email, already submitted attempt or unmet prerequisite; 500 unexpected error. Standard body: {status:400,code:"VALIDATION_ERROR",message:"Invalid input",fieldErrors:{email:"Invalid email"}}. Do not expose stack traces. Logout is client-side in V1. API contract changes require documentation and coordinated frontend updates.
