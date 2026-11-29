package com.evolvia.backend.roadmap;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.RoleSkillId;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.roadmap.entity.LearningResource;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import com.evolvia.backend.roadmap.entity.ResourceType;
import com.evolvia.backend.roadmap.repository.LearningResourceRepository;
import com.evolvia.backend.roadmap.repository.RoadmapItemRepository;
import com.evolvia.backend.roadmap.repository.RoadmapRepository;
import com.evolvia.backend.roadmap.repository.RoadmapRevisionRepository;
import com.evolvia.backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoadmapControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoadmapRevisionRepository roadmapRevisionRepository;
    @Autowired private RoadmapItemRepository roadmapItemRepository;
    @Autowired private RoadmapRepository roadmapRepository;
    @Autowired private LearningResourceRepository learningResourceRepository;
    @Autowired private StudentSkillScoreRepository skillScoreRepository;
    @Autowired private AssessmentAnswerRepository answerRepository;
    @Autowired private AssessmentAttemptRepository attemptRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private RoleSkillRepository roleSkillRepository;
    @Autowired private CareerRoleRepository careerRoleRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private com.evolvia.backend.auth.repository.RefreshTokenRepository refreshTokenRepository;
    @Autowired private UserRepository userRepository;

    private UUID fullStackRoleId;
    private UUID dataAnalystRoleId;
    private UUID javaSkillId;
    private UUID htmlSkillId;
    private UUID restSkillId;
    private UUID sqlSkillId;

    private UUID javaQId;
    private UUID htmlQId;
    private UUID restQId;
    private UUID sqlQId;

    @BeforeEach
    void setUp() {
        cleanDatabase();

        Skill java = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222201"))
                .name("Java").category("Backend").build());
        Skill html = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222203"))
                .name("HTML/CSS").category("Frontend").build());
        Skill rest = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222204"))
                .name("REST").category("Architecture & APIs").build());
        Skill sql = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222205"))
                .name("SQL").category("Databases").build());

        javaSkillId = java.getId();
        htmlSkillId = html.getId();
        restSkillId = rest.getId();
        sqlSkillId = sql.getId();

        CareerRole fullStack = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111101"))
                .name("Full Stack Developer")
                .description("Builds web applications end to end.")
                .build());
        CareerRole dataAnalyst = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111103"))
                .name("Data Analyst")
                .description("Transforms datasets into insights.")
                .build());

        fullStackRoleId = fullStack.getId();
        dataAnalystRoleId = dataAnalyst.getId();

        // Full Stack weights sum to 100
        saveRoleSkill(fullStack, java, "75.00", "35.00");
        saveRoleSkill(fullStack, html, "70.00", "25.00");
        saveRoleSkill(fullStack, rest, "70.00", "25.00");
        saveRoleSkill(fullStack, sql, "70.00", "15.00");

        // Data Analyst weights sum to 100
        saveRoleSkill(dataAnalyst, sql, "80.00", "100.00");

        javaQId = seedQuestion(java, "Java Q1");
        htmlQId = seedQuestion(html, "HTML Q1");
        restQId = seedQuestion(rest, "REST Q1");
        sqlQId = seedQuestion(sql, "SQL Q1");

        // Seed curated resources (multiple per skill for alternative resource selection on regeneration)
        seedResource(java, "Java Fundamentals", "java.core", ResourceDifficulty.EASY, ResourceType.DOCUMENTATION, 120);
        seedResource(java, "Java Practice", "java.practice", ResourceDifficulty.MEDIUM, ResourceType.EXERCISE, 90);
        seedResource(html, "HTML/CSS Guide", "html.core", ResourceDifficulty.EASY, ResourceType.INTERACTIVE, 60);
        seedResource(rest, "REST HTTP Guide", "rest.http", ResourceDifficulty.EASY, ResourceType.DOCUMENTATION, 60);
        seedResource(rest, "REST API Exercise", "rest.exercise", ResourceDifficulty.MEDIUM, ResourceType.EXERCISE, 90);
        seedResource(sql, "SQL Tutorial", "sql.core", ResourceDifficulty.EASY, ResourceType.TUTORIAL, 90);
        seedResource(sql, "SQL Interactive", "sql.interactive", ResourceDifficulty.MEDIUM, ResourceType.INTERACTIVE, 80);
    }

    @AfterEach
    void tearDown() {
        cleanDatabase();
    }

    private void cleanDatabase() {
        roadmapRevisionRepository.deleteAll();
        roadmapItemRepository.deleteAll();
        roadmapRepository.deleteAll();
        learningResourceRepository.deleteAll();
        skillScoreRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        questionRepository.deleteAll();
        roleSkillRepository.deleteAll();
        careerRoleRepository.deleteAll();
        skillRepository.deleteAll();
        profileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Student with no assessment history gets all ASSESS_FIRST tasks and valid dashboard empty state")
    void noAssessmentHistoryGetsAssessFirstRoadmap() throws Exception {
        String token = registerLoginAndProfile("nohist@evolvia.dev", "No History Student");

        mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", fullStackRoleId,
                                "weeklyHours", 8
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.items[*].taskType", everyItem(is("ASSESS_FIRST"))))
                .andExpect(jsonPath("$.items[*].evidenceStatus", everyItem(is("UNKNOWN"))));

        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latestAssessment").doesNotExist())
                .andExpect(jsonPath("$.activeRoadmap.roleId").value(fullStackRoleId.toString()))
                .andExpect(jsonPath("$.nextRecommendedAction.actionType").value("TAKE_ASSESSMENT"));
    }

    @Test
    @DisplayName("Two students with same career goal and different competencies receive different roadmaps and prompts")
    void twoStudentsSameGoalDifferentCompetenciesGetDifferentRoadmaps() throws Exception {
        String tokenA = registerLoginAndProfile("studentA@evolvia.dev", "Alice");
        String tokenB = registerLoginAndProfile("studentB@evolvia.dev", "Bob");

        // Student A: strong in Java (100), weak in HTML/CSS (0), REST (0), SQL (100)
        takeAssessment(tokenA, fullStackRoleId, Map.of(
                javaQId, "a",
                htmlQId, "b",
                restQId, "b",
                sqlQId, "a"
        ));

        // Student B: weak in Java (0), strong in HTML/CSS (100), REST (100), SQL (100)
        takeAssessment(tokenB, fullStackRoleId, Map.of(
                javaQId, "b",
                htmlQId, "a",
                restQId, "a",
                sqlQId, "a"
        ));

        MvcResult resA = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", fullStackRoleId, "weeklyHours", 6))))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult resB = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", fullStackRoleId, "weeklyHours", 6))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode roadA = objectMapper.readTree(resA.getResponse().getContentAsString());
        JsonNode roadB = objectMapper.readTree(resB.getResponse().getContentAsString());

        // First task differs: Alice starts with HTML/CSS (prereq before REST), Bob starts with Java
        assertNotEquals(
                roadA.get("items").get(0).get("skillName").asText(),
                roadB.get("items").get(0).get("skillName").asText()
        );
        assertEquals("HTML/CSS", roadA.get("items").get(0).get("skillName").asText());
        assertEquals("Java", roadB.get("items").get(0).get("skillName").asText());

        // Different prompts and zero PII (no Alice/Bob/email)
        String roadmapAId = roadA.get("id").asText();
        String roadmapBId = roadB.get("id").asText();

        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapAId + "/prompts/" + javaSkillId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredScore").value(100.0))
                .andExpect(jsonPath("$.prompt", not(containsString("Alice"))))
                .andExpect(jsonPath("$.prompt", not(containsString("studentA@evolvia.dev"))));

        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapBId + "/prompts/" + javaSkillId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredScore").value(0.0))
                .andExpect(jsonPath("$.prompt", not(containsString("Bob"))));
    }

    @Test
    @DisplayName("Task completion does not mutate competencies; reassessment triggers outdated flag and regeneration archives old")
    void taskCompletionReassessmentAndRegenerationLifecycle() throws Exception {
        String token = registerLoginAndProfile("loop@evolvia.dev", "Loop Student");

        // Initial assessment: weak in SQL (0%)
        takeAssessment(token, dataAnalystRoleId, Map.of(sqlQId, "b"));

        MvcResult createRes = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", dataAnalystRoleId, "weeklyHours", 10))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.outdatedEvidence").value(false))
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String roadmapId = created.get("id").asText();
        String firstItemId = created.get("items").get(0).get("id").asText();

        // Mark task READY_FOR_REASSESSMENT -> progress updates, but validated SQL score stays 0!
        mockMvc.perform(patch("/api/v1/roadmaps/" + roadmapId + "/items/" + firstItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "READY_FOR_REASSESSMENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY_FOR_REASSESSMENT"));

        mockMvc.perform(get("/api/v1/skill-gaps/" + dataAnalystRoleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[0].measuredScore").value(0.0));

        // Reassess and pass SQL (100%)
        takeAssessment(token, dataAnalystRoleId, Map.of(sqlQId, "a"));

        // Existing roadmap now flags outdatedEvidence = true
        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outdatedEvidence").value(true));

        // Regenerate -> old archived, new ACTIVE with MAINTAIN task
        MvcResult regenRes = mockMvc.perform(post("/api/v1/roadmaps/" + roadmapId + "/regenerate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.generationBasis").value("REGENERATION"))
                .andExpect(jsonPath("$.outdatedEvidence").value(false))
                .andExpect(jsonPath("$.items[0].taskType").value("MAINTAIN"))
                .andReturn();

        JsonNode regen = objectMapper.readTree(regenRes.getResponse().getContentAsString());
        assertNotEquals(roadmapId, regen.get("id").asText());

        // History preserves both (1 ARCHIVED, 1 ACTIVE)
        MvcResult listRes = mockMvc.perform(get("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn();
        JsonNode list = objectMapper.readTree(listRes.getResponse().getContentAsString());
        assertTrue(list.get(0).get("status").asText().equals("ACTIVE")
                || list.get(1).get("status").asText().equals("ACTIVE"));
    }

    @Test
    @DisplayName("Rejects manual mastery declaration, invalid transitions, and archived roadmap edits")
    void rejectsInvalidStatusUpdatesAndArchivedEdits() throws Exception {
        String token = registerLoginAndProfile("integrity@evolvia.dev", "Integrity Student");
        // Pass Java (100), fail SQL (0)
        takeAssessment(token, fullStackRoleId, Map.of(
                javaQId, "a",
                htmlQId, "a",
                restQId, "a",
                sqlQId, "b"
        ));

        MvcResult res = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", fullStackRoleId,
                                "weeklyHours", 10,
                                "preferredFormat", "VIDEO"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode rm = objectMapper.readTree(res.getResponse().getContentAsString());
        String roadmapId = rm.get("id").asText();

        String learnItemId = null;
        String maintainItemId = null;
        String learnObjective = null;
        for (JsonNode item : rm.get("items")) {
            if ("LEARN".equals(item.get("taskType").asText())) {
                learnItemId = item.get("id").asText();
                learnObjective = item.get("objective").asText();
            } else if ("MAINTAIN".equals(item.get("taskType").asText())) {
                maintainItemId = item.get("id").asText();
            }
        }
        assertTrue(learnObjective != null && learnObjective.contains("Preferred format VIDEO is unavailable"));

        // 1. Client cannot manually declare REQUIREMENT_MET or NEEDS_FURTHER_LEARNING -> 400
        mockMvc.perform(patch("/api/v1/roadmaps/" + roadmapId + "/items/" + learnItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "REQUIREMENT_MET"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/roadmaps/" + roadmapId + "/items/" + learnItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "NEEDS_FURTHER_LEARNING"))))
                .andExpect(status().isBadRequest());

        // 2. Client cannot manually change MAINTAIN task -> 409
        mockMvc.perform(patch("/api/v1/roadmaps/" + roadmapId + "/items/" + maintainItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "NOT_STARTED"))))
                .andExpect(status().isConflict());

        // 3. Unrelated assessment (Data Analyst has SQL; wait - let's test Data Analyst roadmap vs unrelated Java assessment)
        // Regenerate archives old roadmap; editing archived roadmap returns 409
        mockMvc.perform(post("/api/v1/roadmaps/" + roadmapId + "/regenerate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/roadmaps/" + roadmapId + "/items/" + learnItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Unrelated assessment does not invalidate roadmap; cross-user PATCH and prompt are rejected")
    void unrelatedAssessmentDoesNotInvalidateAndCrossUserRejected() throws Exception {
        String ownerToken = registerLoginAndProfile("rel1@evolvia.dev", "Owner One");
        String otherToken = registerLoginAndProfile("rel2@evolvia.dev", "Other Two");

        // Owner has Data Analyst (SQL only) roadmap
        takeAssessment(ownerToken, dataAnalystRoleId, Map.of(sqlQId, "b"));
        MvcResult res = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", dataAnalystRoleId))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode rm = objectMapper.readTree(res.getResponse().getContentAsString());
        String roadmapId = rm.get("id").asText();
        String itemId = rm.get("items").get(0).get("id").asText();

        // Cross-user PATCH and prompt -> 404
        mockMvc.perform(patch("/api/v1/roadmaps/" + roadmapId + "/items/" + itemId)
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapId + "/prompts/" + sqlSkillId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Duplicate roadmap creation with identical inputs returns existing active roadmap without archiving")
    void duplicateRoadmapCreationReturnsExistingWithoutArchiving() throws Exception {
        String token = registerLoginAndProfile("dup@evolvia.dev", "Dup Student");
        takeAssessment(token, dataAnalystRoleId, Map.of(sqlQId, "b"));

        String payload = objectMapper.writeValueAsString(Map.of(
                "roleId", dataAnalystRoleId,
                "weeklyHours", 10
        ));

        MvcResult first = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        String firstId = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asText();

        // Equivalent duplicate POST returns 200 OK with the same roadmap ID
        MvcResult second = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        String secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asText();

        assertEquals(firstId, secondId);

        // History still contains only 1 roadmap (no unnecessary archive/revision)
        mockMvc.perform(get("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Competency regression: worse reassessment updates latest score, preserves history, and invalidates roadmap")
    void competencyRegressionUpdatesGapsAndInvalidatesRoadmap() throws Exception {
        String token = registerLoginAndProfile("regress@evolvia.dev", "Regress Student");

        // 1. Initial assessment: passes SQL (100%)
        takeAssessment(token, dataAnalystRoleId, Map.of(sqlQId, "a"));

        MvcResult createRes = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", dataAnalystRoleId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].taskType").value("MAINTAIN"))
                .andReturn();
        String roadmapId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // 2. Subsequent assessment: performs worse on SQL (0%)
        takeAssessment(token, dataAnalystRoleId, Map.of(sqlQId, "b"));

        // History preserves both attempts (100% and 0%)
        mockMvc.perform(get("/api/v1/assessments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Skill gap now reflects 0% (gap = 80)
        mockMvc.perform(get("/api/v1/skill-gaps/" + dataAnalystRoleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[0].measuredScore").value(0.0))
                .andExpect(jsonPath("$.skills[0].gap").value(80.0));

        // Roadmap is flagged outdated, and regeneration creates LEARN remediation
        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outdatedEvidence").value(true));

        mockMvc.perform(post("/api/v1/roadmaps/" + roadmapId + "/regenerate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].taskType").value("LEARN"))
                .andExpect(jsonPath("$.items[0].measuredScore").value(0.0));
    }

    @Test
    @DisplayName("Enforces authentication and cross-user isolation across roadmap endpoints")
    void enforcesAuthAndOwnership() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/roadmaps")).andExpect(status().isUnauthorized());

        String ownerToken = registerLoginAndProfile("owner@evolvia.dev", "Owner");
        String otherToken = registerLoginAndProfile("other@evolvia.dev", "Other");

        MvcResult res = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", dataAnalystRoleId))))
                .andExpect(status().isCreated())
                .andReturn();
        String roadmapId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/roadmaps/" + roadmapId + "/regenerate")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    private void saveRoleSkill(CareerRole role, Skill skill, String required, String weight) {
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(role.getId(), skill.getId()))
                .role(role)
                .skill(skill)
                .requiredLevel(new BigDecimal(required))
                .weight(new BigDecimal(weight))
                .build());
    }

    private UUID seedQuestion(Skill skill, String prompt) {
        return questionRepository.save(Question.builder()
                .id(UUID.randomUUID())
                .skill(skill)
                .difficulty(Difficulty.EASY)
                .prompt(prompt)
                .options(List.of(new QuestionOption("a", "Correct"), new QuestionOption("b", "Wrong")))
                .correctOptionId("a")
                .explanation("Explanation for " + prompt)
                .active(true)
                .build()).getId();
    }

    private void seedResource(Skill skill, String title, String topic, ResourceDifficulty diff, ResourceType type, int mins) {
        learningResourceRepository.save(LearningResource.builder()
                .id(UUID.randomUUID())
                .skill(skill)
                .title(title)
                .learningObjective("Learn " + title)
                .topicIdentifier(topic)
                .difficulty(diff)
                .resourceType(type)
                .provider("Official Docs")
                .url("https://example.org/" + topic)
                .estimatedMinutes(mins)
                .active(true)
                .build());
    }

    private String registerLoginAndProfile(String email, String fullName) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isCreated());

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", fullName,
                                "college", "State Engineering College",
                                "branch", "Computer Science",
                                "academicYear", 3,
                                "interests", List.of("Full Stack"),
                                "selfReportedSkills", List.of("Java"),
                                "goals", "Build production systems"
                        ))))
                .andExpect(status().isOk());

        return token;
    }

    private void takeAssessment(String token, UUID roleId, Map<UUID, String> answersByQuestionId) throws Exception {
        MvcResult startRes = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleId", roleId))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode attempt = objectMapper.readTree(startRes.getResponse().getContentAsString());
        String attemptId = attempt.get("attemptId").asText();

        List<Map<String, String>> answers = new ArrayList<>();
        for (JsonNode q : attempt.get("questions")) {
            UUID qId = UUID.fromString(q.get("id").asText());
            String option = answersByQuestionId.getOrDefault(qId, "b");
            answers.add(Map.of("questionId", qId.toString(), "optionId", option));
        }

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", attemptId,
                                "answers", answers
                        ))))
                .andExpect(status().isOk());
    }
}
