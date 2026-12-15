package com.evolvia.backend.diagnostic;

import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.entity.QuestionProvenance;
import com.evolvia.backend.assessment.entity.QuestionReviewStatus;
import com.evolvia.backend.assessment.entity.QuestionType;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import com.evolvia.backend.assessment.repository.StudentSubtopicScoreRepository;
import com.evolvia.backend.assessment.repository.StudentTopicScoreRepository;
import com.evolvia.backend.auth.repository.RefreshTokenRepository;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.RoleSkillId;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.competency.repository.CompetencyProcessingLogRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyEventRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.competency.service.CompetencyEvidenceService;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanRepository;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanTargetRepository;
import com.evolvia.backend.profile.entity.StudentProfile;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.user.entity.Role;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WeaknessDetectionAndReassessmentTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private com.evolvia.backend.adaptive.repository.AdaptiveStrategyHistoryRepository adaptiveStrategyHistoryRepository;
    @Autowired private com.evolvia.backend.adaptive.repository.LearningSessionRepository learningSessionRepository;
    @Autowired private com.evolvia.backend.adaptive.repository.ResourceFeedbackRepository resourceFeedbackRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private CareerRoleRepository careerRoleRepository;
    @Autowired private RoleSkillRepository roleSkillRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private SkillTopicRepository topicRepository;
    @Autowired private SkillSubtopicRepository subtopicRepository;
    @Autowired private ConceptPrerequisiteRepository prerequisiteRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private AssessmentAttemptRepository attemptRepository;
    @Autowired private AssessmentAnswerRepository answerRepository;
    @Autowired private StudentSkillScoreRepository skillScoreRepository;
    @Autowired private StudentTopicScoreRepository topicScoreRepository;
    @Autowired private StudentSubtopicScoreRepository subtopicScoreRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private CompetencyEvidenceService competencyEvidenceService;
    @Autowired private StudentCompetencyEventRepository eventRepository;
    @Autowired private StudentCompetencyProfileRepository competencyProfileRepository;
    @Autowired private CompetencyProcessingLogRepository processingLogRepository;
    @Autowired private ReassessmentPlanTargetRepository planTargetRepository;
    @Autowired private ReassessmentPlanRepository planRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private UUID roleId;
    private UUID prereqSkillId;
    private UUID targetSkillId;
    private UUID topic1Id;
    private UUID topic2Id;
    private UUID subtopic1Id;
    private String tokenA;
    private String tokenB;

    @BeforeEach
    void setUp() throws Exception {
        cleanAll();

        Skill prereqSkill = skillRepository.save(Skill.builder()
                .id(UUID.randomUUID()).name("Java Core").category("Backend").build());
        Skill targetSkill = skillRepository.save(Skill.builder()
                .id(UUID.randomUUID()).name("REST APIs").category("Backend").build());
        prereqSkillId = prereqSkill.getId();
        targetSkillId = targetSkill.getId();

        CareerRole role = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.randomUUID()).name("Backend Engineer").description("Backend").build());
        roleId = role.getId();
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(roleId, prereqSkillId)).role(role).skill(prereqSkill)
                .weight(new BigDecimal("60.00")).requiredLevel(new BigDecimal("75.00")).build());
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(roleId, targetSkillId)).role(role).skill(targetSkill)
                .weight(new BigDecimal("40.00")).requiredLevel(new BigDecimal("75.00")).build());

        SkillTopic t1 = topicRepository.save(SkillTopic.builder()
                .id(UUID.randomUUID()).skill(prereqSkill).slug("java.concurrency").name("Concurrency")
                .description("Concurrency").difficulty(Difficulty.MEDIUM).displayOrder(1)
                .learningObjective("Threads").active(true).createdAt(Instant.now()).build());
        SkillTopic t2 = topicRepository.save(SkillTopic.builder()
                .id(UUID.randomUUID()).skill(prereqSkill).slug("java.collections").name("Collections")
                .description("Collections").difficulty(Difficulty.EASY).displayOrder(2)
                .learningObjective("Collections").active(true).createdAt(Instant.now()).build());
        topic1Id = t1.getId();
        topic2Id = t2.getId();

        SkillSubtopic st1 = subtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.randomUUID()).skill(prereqSkill).topic(t1).slug("java.concurrency.locks").name("Locks")
                .description("Locks").displayOrder(1)
                .difficulty(Difficulty.MEDIUM).learningObjective("Locks").active(true).createdAt(Instant.now()).build());
        subtopic1Id = st1.getId();

        prerequisiteRepository.save(ConceptPrerequisite.builder()
                .id(UUID.randomUUID())
                .targetType(ConceptType.SKILL).targetSkill(targetSkill)
                .prerequisiteType(ConceptType.SKILL).prerequisiteSkill(prereqSkill)
                .strength(PrerequisiteStrength.REQUIRED)
                .rationale("REST requires Core Java")
                .createdAt(Instant.now())
                .build());

        // Seed 8 questions for prereqSkill (6 on t1/st1, 2 on t2) with misconception tags on B
        for (int i = 0; i < 8; i++) {
            SkillTopic topic = i < 6 ? t1 : t2;
            SkillSubtopic sub = i < 6 ? st1 : null;
            Difficulty d = i % 3 == 0 ? Difficulty.EASY : (i % 3 == 1 ? Difficulty.MEDIUM : Difficulty.HARD);
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID())
                    .questionGroupId(UUID.randomUUID())
                    .version(1)
                    .skill(prereqSkill)
                    .topic(topic)
                    .subtopic(sub)
                    .difficulty(d)
                    .questionType(QuestionType.MCQ_SINGLE)
                    .provenance(QuestionProvenance.CURATED)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("Java Q" + i)
                    .options(List.of(
                            new QuestionOption("A", "Correct"),
                            new QuestionOption("B", "Wrong lock", "RACE_CONDITION_CONFUSION"),
                            new QuestionOption("C", "Wrong C"),
                            new QuestionOption("D", "Wrong D")
                    ))
                    .correctOptionId("A")
                    .explanation("Explanation " + i)
                    .active(true)
                    .build());
        }

        // Seed 6 questions for targetSkill
        SkillTopic restT1 = topicRepository.save(SkillTopic.builder()
                .id(UUID.randomUUID()).skill(targetSkill).slug("rest.http").name("HTTP Semantics")
                .description("HTTP").difficulty(Difficulty.EASY).displayOrder(1)
                .learningObjective("HTTP").active(true).createdAt(Instant.now()).build());
        for (int i = 0; i < 6; i++) {
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID())
                    .questionGroupId(UUID.randomUUID())
                    .version(1)
                    .skill(targetSkill)
                    .topic(restT1)
                    .difficulty(i % 2 == 0 ? Difficulty.EASY : Difficulty.MEDIUM)
                    .questionType(QuestionType.MCQ_SINGLE)
                    .provenance(QuestionProvenance.CURATED)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("REST Q" + i)
                    .options(List.of(
                            new QuestionOption("A", "Correct"),
                            new QuestionOption("B", "Wrong B"),
                            new QuestionOption("C", "Wrong C"),
                            new QuestionOption("D", "Wrong D")
                    ))
                    .correctOptionId("A")
                    .explanation("REST Exp " + i)
                    .active(true)
                    .build());
        }

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        tokenA = createAndLoginStudent("diag-a-" + suffix + "@evolvia.test");
        tokenB = createAndLoginStudent("diag-b-" + suffix + "@evolvia.test");
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        cleanAll();
    }

    private void cleanAll() {
        resourceFeedbackRepository.deleteAll();
        learningSessionRepository.deleteAll();
        adaptiveStrategyHistoryRepository.deleteAll();
        eventRepository.deleteAll();
        competencyProfileRepository.deleteAll();
        processingLogRepository.deleteAll();
        subtopicScoreRepository.deleteAll();
        topicScoreRepository.deleteAll();
        skillScoreRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        planTargetRepository.deleteAll();
        planRepository.deleteAll();
        prerequisiteRepository.deleteAll();
        questionRepository.deleteAll();
        subtopicRepository.deleteAll();
        topicRepository.deleteAll();
        roleSkillRepository.deleteAll();
        careerRoleRepository.deleteAll();
        skillRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String createAndLoginStudent(String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Password123!"))))
                .andExpect(status().isCreated());
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Student " + email,
                                "college", "COEP",
                                "branch", "CSE",
                                "academicYear", 3,
                                "interests", List.of("Backend"),
                                "selfReportedSkills", List.of("Java"),
                                "goals", "Backend Engineer"))))
                .andExpect(status().isOk());
        return token;
    }

    @Test
    void weaknessDetection_distinguishesUnassessedWeaknessMisconceptionsAndCreatesTargetedPlan() throws Exception {
        // 1. Before any assessment: 0 weaknesses, both skills appear in diagnosticNeeds as UNASSESSED
        mockMvc.perform(get("/api/v1/diagnostics/weaknesses?roleId=" + roleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithmVersion").value("WEAKNESS_V1"))
                .andExpect(jsonPath("$.demonstratedWeaknessCount").value(0))
                .andExpect(jsonPath("$.unassessedCount", greaterThan(0)));

        // 2. Start 5-question Java Core skill assessment, answer ALL wrong ("B" -> RACE_CONDITION_CONFUSION)
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SKILL",
                                "scopeId", prereqSkillId.toString(),
                                "questionCount", 5))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode startJson = objectMapper.readTree(start.getResponse().getContentAsString());

        // Active attempt must NEVER expose misconceptionTag
        assertThat(start.getResponse().getContentAsString()).doesNotContain("RACE_CONDITION_CONFUSION");

        List<Map<String, String>> wrongAnswers = new ArrayList<>();
        for (JsonNode q : startJson.get("questions")) {
            wrongAnswers.add(Map.of("questionId", q.get("id").asText(), "optionId", "B"));
        }
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", startJson.get("attemptId").asText(),
                                "answers", wrongAnswers))))
                .andExpect(status().isOk());

        // 3. Java Core is now DEMONSTRATED_WEAKNESS (0.00%) with cautious possible misconception; REST APIs stays UNASSESSED
        mockMvc.perform(get("/api/v1/diagnostics/weaknesses?roleId=" + roleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demonstratedWeaknessCount", greaterThan(0)))
                .andExpect(jsonPath("$.weaknesses[0].diagnosticCategory").value("DEMONSTRATED_WEAKNESS"))
                .andExpect(jsonPath("$.weaknesses[0].possibleMisconceptions[0]").value(
                        org.hamcrest.Matchers.containsString("Possible misconception: RACE_CONDITION_CONFUSION")));

        // 4. Create plan with overlapping targets (SKILL + TOPIC) -> consolidates to 1 target cleanly
        MvcResult planRes = mockMvc.perform(post("/api/v1/reassessments/plans")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "questionCount", 3,
                                "targets", List.of(
                                        Map.of("granularity", "SKILL", "conceptId", prereqSkillId.toString()),
                                        Map.of("granularity", "TOPIC", "conceptId", topic1Id.toString())
                                )))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targets", hasSize(1)))
                .andExpect(jsonPath("$.targets[0].granularity").value("TOPIC"))
                .andExpect(jsonPath("$.canStart").value(true))
                .andReturn();
        String planId = objectMapper.readTree(planRes.getResponse().getContentAsString()).get("planId").asText();

        // 5. Cross-user isolation: Student B cannot start Student A's plan -> 404
        mockMvc.perform(post("/api/v1/reassessments/plans/" + planId + "/start")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 6. Concurrent starts on Student A's plan: exactly 1 succeeds (201), other gets 409
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> c = () -> mockMvc.perform(post("/api/v1/reassessments/plans/" + planId + "/start")
                            .header("Authorization", "Bearer " + tokenA))
                    .andReturn().getResponse().getStatus();
            List<Future<Integer>> results = pool.invokeAll(List.of(c, c));
            List<Integer> codes = List.of(results.get(0).get(), results.get(1).get());
            assertThat(codes).containsExactlyInAnyOrder(201, 409);
        }

        // 7. Starting again after STARTED fails with 409
        mockMvc.perform(post("/api/v1/reassessments/plans/" + planId + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict());
    }

    @Test
    void targetedReassessment_recordsBeforeAfterOutcomeAndExcludesDrafts() throws Exception {
        // Seed a DRAFT question on topic1 and verify it is never selected in assessments
        UUID draftId = UUID.randomUUID();
        Skill prereqSkill = skillRepository.findById(prereqSkillId).orElseThrow();
        SkillTopic topic1 = topicRepository.findById(topic1Id).orElseThrow();
        SkillSubtopic st1 = subtopicRepository.findAll().stream()
                .filter(s -> s.getTopic().getId().equals(topic1Id))
                .findFirst().orElseThrow();
        questionRepository.saveAndFlush(Question.builder()
                .id(draftId)
                .questionGroupId(UUID.randomUUID())
                .version(1)
                .skill(prereqSkill)
                .topic(topic1)
                .subtopic(st1)
                .difficulty(Difficulty.EASY)
                .questionType(QuestionType.MCQ_SINGLE)
                .provenance(QuestionProvenance.AI_GENERATED_DRAFT)
                .reviewStatus(QuestionReviewStatus.DRAFT)
                .prompt("UNPUBLISHED_DRAFT_MARKER: Should never appear in assessment")
                .options(List.of(
                        new QuestionOption("A", "Ans A"),
                        new QuestionOption("B", "Ans B"),
                        new QuestionOption("C", "Ans C"),
                        new QuestionOption("D", "Ans D")))
                .correctOptionId("A")
                .explanation("Draft explanation.")
                .active(false)
                .build());

        // Fail Java Core first so it becomes DEMONSTRATED_WEAKNESS (0%)
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SKILL",
                                "scopeId", prereqSkillId.toString(),
                                "questionCount", 5))))
                .andExpect(status().isCreated())
                .andReturn();
        assertThat(start.getResponse().getContentAsString()).doesNotContain("UNPUBLISHED_DRAFT_MARKER");
        JsonNode startJson = objectMapper.readTree(start.getResponse().getContentAsString());
        List<Map<String, String>> wrongAnswers = new ArrayList<>();
        for (JsonNode q : startJson.get("questions")) {
            wrongAnswers.add(Map.of("questionId", q.get("id").asText(), "optionId", "B"));
        }
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", startJson.get("attemptId").asText(),
                                "answers", wrongAnswers))))
                .andExpect(status().isOk());

        // Create and start targeted reassessment on topic1 (3 fresh questions)
        MvcResult planRes = mockMvc.perform(post("/api/v1/reassessments/plans")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "questionCount", 3,
                                "targets", List.of(Map.of("granularity", "TOPIC", "conceptId", topic1Id.toString()))))))
                .andExpect(status().isCreated())
                .andReturn();
        String planId = objectMapper.readTree(planRes.getResponse().getContentAsString()).get("planId").asText();

        MvcResult tStart = mockMvc.perform(post("/api/v1/reassessments/plans/" + planId + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();
        assertThat(tStart.getResponse().getContentAsString()).doesNotContain("UNPUBLISHED_DRAFT_MARKER");
        JsonNode tStartJson = objectMapper.readTree(tStart.getResponse().getContentAsString());
        List<Map<String, String>> rightAnswers = new ArrayList<>();
        for (JsonNode q : tStartJson.get("questions")) {
            rightAnswers.add(Map.of("questionId", q.get("id").asText(), "optionId", "A"));
        }

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", tStartJson.get("attemptId").asText(),
                                "answers", rightAnswers))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetedOutcome.planId").value(planId))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].beforeProficiency").value(0.0))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].afterProficiency", greaterThan(0.0)))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].comparableImprovement").value(true));

        // Career recommendations remain available and preserve LATEST_ELIGIBLE parity
        mockMvc.perform(get("/api/v1/recommendations")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations").isArray());
    }
}
