package com.evolvia.backend.adaptive;

import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.adaptive.repository.AdaptiveStrategyHistoryRepository;
import com.evolvia.backend.adaptive.repository.DiscoveredResourceConceptRepository;
import com.evolvia.backend.adaptive.repository.DiscoveredResourceRepository;
import com.evolvia.backend.adaptive.repository.LearningSessionRepository;
import com.evolvia.backend.adaptive.repository.ProviderQuotaUsageRepository;
import com.evolvia.backend.adaptive.repository.ResourceFeedbackRepository;
import com.evolvia.backend.adaptive.service.ProviderQuotaService;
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
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanRepository;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanTargetRepository;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.roadmap.entity.LearningResource;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import com.evolvia.backend.roadmap.entity.ResourceType;
import com.evolvia.backend.roadmap.repository.LearningResourceRepository;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdaptiveLearningControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ProviderQuotaService quotaService;

    @Autowired private ResourceFeedbackRepository feedbackRepository;
    @Autowired private LearningSessionRepository sessionRepository;
    @Autowired private AdaptiveStrategyHistoryRepository strategyHistoryRepository;
    @Autowired private DiscoveredResourceConceptRepository discoveredConceptRepository;
    @Autowired private DiscoveredResourceRepository discoveredResourceRepository;
    @Autowired private ProviderQuotaUsageRepository quotaRepository;

    @Autowired private StudentCompetencyEventRepository eventRepository;
    @Autowired private StudentCompetencyProfileRepository competencyProfileRepository;
    @Autowired private CompetencyProcessingLogRepository processingLogRepository;
    @Autowired private StudentSubtopicScoreRepository subtopicScoreRepository;
    @Autowired private StudentTopicScoreRepository topicScoreRepository;
    @Autowired private StudentSkillScoreRepository skillScoreRepository;
    @Autowired private AssessmentAnswerRepository answerRepository;
    @Autowired private AssessmentAttemptRepository attemptRepository;
    @Autowired private ReassessmentPlanTargetRepository planTargetRepository;
    @Autowired private ReassessmentPlanRepository planRepository;
    @Autowired private LearningResourceRepository learningResourceRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private SkillSubtopicRepository subtopicRepository;
    @Autowired private SkillTopicRepository topicRepository;
    @Autowired private RoleSkillRepository roleSkillRepository;
    @Autowired private CareerRoleRepository careerRoleRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private UserRepository userRepository;

    private String tokenA;
    private String tokenB;
    private UUID roleId;
    private UUID skillId;
    private UUID resourceId;

    @BeforeEach
    void setUp() throws Exception {
        cleanup();
        feedbackRepository.deleteAll();
        sessionRepository.deleteAll();
        strategyHistoryRepository.deleteAll();
        discoveredConceptRepository.deleteAll();
        discoveredResourceRepository.deleteAll();
        quotaRepository.deleteAll();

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
        learningResourceRepository.deleteAll();
        questionRepository.deleteAll();
        subtopicRepository.deleteAll();
        topicRepository.deleteAll();
        roleSkillRepository.deleteAll();
        careerRoleRepository.deleteAll();
        skillRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();

        CareerRole role = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.randomUUID()).name("Backend Engineer").description("Backend").build());
        roleId = role.getId();

        Skill skill = skillRepository.save(Skill.builder()
                .id(UUID.randomUUID()).name("HTTP & REST").category("Backend").build());
        skillId = skill.getId();
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(roleId, skillId)).role(role).skill(skill)
                .requiredLevel(BigDecimal.valueOf(75)).weight(BigDecimal.valueOf(1.0)).build());

        SkillTopic topic = topicRepository.save(SkillTopic.builder()
                .id(UUID.randomUUID()).skill(skill).slug("rest.core").name("HTTP Methods")
                .description("Methods").difficulty(Difficulty.EASY).displayOrder(1)
                .learningObjective("Understand HTTP methods").active(true).createdAt(Instant.now()).build());
        SkillSubtopic sub = subtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.randomUUID()).topic(topic).skill(skill).slug("rest.core.verbs").name("Idempotent Verbs")
                .description("Verbs").difficulty(Difficulty.EASY).displayOrder(1)
                .learningObjective("Idempotent HTTP verbs").active(true).createdAt(Instant.now()).build());

        for (int i = 0; i < 5; i++) {
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID()).questionGroupId(UUID.randomUUID()).version(1)
                    .skill(skill).topic(topic).subtopic(sub)
                    .difficulty(i < 3 ? Difficulty.EASY : Difficulty.MEDIUM)
                    .questionType(QuestionType.MCQ_SINGLE).provenance(QuestionProvenance.CURATED)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("REST Q" + i)
                    .options(List.of(
                            new QuestionOption("A", "Correct"),
                            new QuestionOption("B", "Wrong B"),
                            new QuestionOption("C", "Wrong C"),
                            new QuestionOption("D", "Wrong D")))
                    .correctOptionId("A").explanation("Explanation " + i).active(true).build());
        }

        LearningResource res = learningResourceRepository.save(LearningResource.builder()
                .id(UUID.randomUUID()).skill(skill).topic(topic).subtopic(sub)
                .title("MDN HTTP Overview").learningObjective("Learn HTTP methods")
                .topicIdentifier("rest.core").difficulty(ResourceDifficulty.EASY)
                .resourceType(ResourceType.DOCUMENTATION).provider("MDN")
                .url("https://developer.mozilla.org/en-US/docs/Web/HTTP/Methods")
                .estimatedMinutes(20).active(true).build());
        resourceId = res.getId();

        tokenA = createStudent("adap-a@evolvia.test");
        tokenB = createStudent("adap-b@evolvia.test");
    }

    @org.junit.jupiter.api.AfterEach
    void cleanup() {
        feedbackRepository.deleteAll();
        sessionRepository.deleteAll();
        strategyHistoryRepository.deleteAll();
        discoveredConceptRepository.deleteAll();
        discoveredResourceRepository.deleteAll();
        quotaRepository.deleteAll();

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
        learningResourceRepository.deleteAll();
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

    private String createStudent(String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password123!"))))
                .andExpect(status().isCreated());
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password123!"))))
                .andExpect(status().isOk()).andReturn();
        String tok = objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
        mockMvc.perform(put("/api/v1/profile").header("Authorization", "Bearer " + tok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Student " + email, "college", "COEP", "branch", "CSE",
                                "academicYear", 3, "interests", List.of("Backend"),
                                "selfReportedSkills", List.of("Java"), "goals", "Backend"))))
                .andExpect(status().isOk());
        return tok;
    }

    @Test
    void adaptiveLifecycle_preservesNonInflation_idempotency_feedbackExclusion_andCrossUserIsolation() throws Exception {
        // Repeated GET recommendations must NOT create strategy history or sessions
        mockMvc.perform(get("/api/v1/adaptive/recommendations?roleId=" + roleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategyAlgorithmVersion").value("ADAPTIVE_STRATEGY_V1"))
                .andExpect(jsonPath("$.rankingAlgorithmVersion").value("RESOURCE_RANK_V1"))
                .andExpect(jsonPath("$.recommendations[0].rankedResources[0].metadataVerified").value(true));
        mockMvc.perform(get("/api/v1/adaptive/recommendations?roleId=" + roleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        assertThat(strategyHistoryRepository.count()).isZero();
        assertThat(sessionRepository.count()).isZero();

        // Create learning session with clientRequestId (idempotent replay)
        String reqJson = objectMapper.writeValueAsString(Map.of(
                "roleId", roleId.toString(),
                "granularity", "SKILL",
                "conceptId", skillId.toString(),
                "selectedStrategy", "FOUNDATIONAL_CONCEPT",
                "curatedResourceId", resourceId.toString(),
                "availableMinutes", 30,
                "clientRequestId", "req-123"
        ));
        MvcResult create1 = mockMvc.perform(post("/api/v1/learning-sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(reqJson))
                .andExpect(status().isCreated()).andReturn();
        String sessionId = objectMapper.readTree(create1.getResponse().getContentAsString()).get("sessionId").asText();

        MvcResult create2 = mockMvc.perform(post("/api/v1/learning-sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(reqJson))
                .andExpect(status().isCreated()).andReturn();
        assertThat(objectMapper.readTree(create2.getResponse().getContentAsString()).get("sessionId").asText())
                .isEqualTo(sessionId);

        // Cross-user isolation: Student B gets 404 on Student A's session & tutor prompt
        mockMvc.perform(get("/api/v1/learning-sessions/" + sessionId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/adaptive/sessions/" + sessionId + "/tutor-prompt").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Student A fetches AI tutor prompt (zero PII, zero answer keys)
        MvcResult promptRes = mockMvc.perform(get("/api/v1/adaptive/sessions/" + sessionId + "/tutor-prompt")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedStrategy").value("FOUNDATIONAL_CONCEPT"))
                .andReturn();
        assertThat(promptRes.getResponse().getContentAsString()).doesNotContain("adap-a@evolvia.test");

        // Complete learning session -> competency profile remains UNTOUCHED (no inflation)
        mockMvc.perform(patch("/api/v1/learning-sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED", "reportedMinutes", 25))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        assertThat(competencyProfileRepository.count()).isZero();

        // Invalid transition COMPLETED -> IN_PROGRESS returns 409
        mockMvc.perform(patch("/api/v1/learning-sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isConflict());

        // Feedback NOT_HELPFUL excludes resource; revising to HELPFUL restores it
        mockMvc.perform(post("/api/v1/resources/feedback")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "granularity", "SKILL", "conceptId", skillId.toString(),
                                "curatedResourceId", resourceId.toString(), "rating", "NOT_HELPFUL"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/adaptive/recommendations?roleId=" + roleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].rankedResources").isEmpty());

        mockMvc.perform(post("/api/v1/resources/feedback")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "granularity", "SKILL", "conceptId", skillId.toString(),
                                "curatedResourceId", resourceId.toString(), "rating", "HELPFUL"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/adaptive/recommendations?roleId=" + roleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].rankedResources[0].curatedResourceId").value(resourceId.toString()));
    }

    @Test
    void providerQuotaService_enforcesAtomicConcurrentQuotaLimit() throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            List<Callable<Boolean>> tasks = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                tasks.add(() -> quotaService.tryReserveQuota(ProviderCode.YOUTUBE, 100, 200));
            }
            List<Future<Boolean>> futures = pool.invokeAll(tasks);
            long granted = 0;
            for (Future<Boolean> f : futures) {
                if (Boolean.TRUE.equals(f.get())) granted++;
            }
            assertThat(granted).isEqualTo(2); // 2 * 100 = 200 daily limit
        }
    }

    @Test
    void fullAdaptiveLoop_sessionToTargetedReassessment_rotatesStrategyOnStallAndRecordsBeforeAfter() throws Exception {
        // Seed 3 additional published questions so targeted reassessment has fresh questions after 5-MCQ baseline
        Skill skill = skillRepository.findById(skillId).orElseThrow();
        SkillTopic topic = topicRepository.findAll().get(0);
        SkillSubtopic sub = subtopicRepository.findAll().get(0);
        for (int i = 5; i < 8; i++) {
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID()).questionGroupId(UUID.randomUUID()).version(1)
                    .skill(skill).topic(topic).subtopic(sub)
                    .difficulty(Difficulty.EASY)
                    .questionType(QuestionType.MCQ_SINGLE).provenance(QuestionProvenance.CURATED)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("REST Fresh Q" + i)
                    .options(List.of(
                            new QuestionOption("A", "Correct"),
                            new QuestionOption("B", "Wrong B"),
                            new QuestionOption("C", "Wrong C"),
                            new QuestionOption("D", "Wrong D")))
                    .correctOptionId("A").explanation("Explanation " + i).active(true).build());
        }

        // 1. Baseline SKILL assessment (all wrong -> 0% MEASURED weakness)
        MvcResult start1 = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SKILL", "scopeId", skillId.toString(), "questionCount", 5))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode s1Json = objectMapper.readTree(start1.getResponse().getContentAsString());
        List<Map<String, String>> wrong1 = new ArrayList<>();
        for (JsonNode q : s1Json.get("questions")) {
            wrong1.add(Map.of("questionId", q.get("id").asText(), "optionId", "B"));
        }
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", s1Json.get("attemptId").asText(), "answers", wrong1))))
                .andExpect(status().isOk());

        // 2. Start & complete a FOUNDATIONAL_CONCEPT learning session
        MvcResult sessRes = mockMvc.perform(post("/api/v1/learning-sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "granularity", "SKILL",
                                "conceptId", skillId.toString(),
                                "selectedStrategy", "FOUNDATIONAL_CONCEPT",
                                "curatedResourceId", resourceId.toString(),
                                "availableMinutes", 30))))
                .andExpect(status().isCreated()).andReturn();
        String sessionId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("sessionId").asText();
        mockMvc.perform(patch("/api/v1/learning-sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED", "reportedMinutes", 20))))
                .andExpect(status().isOk());

        // 3. Create, start & submit targeted reassessment (all wrong -> stalled comparable cycle -> strategy rotates!)
        MvcResult planRes = mockMvc.perform(post("/api/v1/reassessments/plans")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "questionCount", 3,
                                "targets", List.of(Map.of("granularity", "SKILL", "conceptId", skillId.toString()))))))
                .andExpect(status().isCreated()).andReturn();
        String planId = objectMapper.readTree(planRes.getResponse().getContentAsString()).get("planId").asText();

        MvcResult tStart = mockMvc.perform(post("/api/v1/reassessments/plans/" + planId + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated()).andReturn();
        JsonNode tStartJson = objectMapper.readTree(tStart.getResponse().getContentAsString());
        List<Map<String, String>> wrong2 = new ArrayList<>();
        for (JsonNode q : tStartJson.get("questions")) {
            wrong2.add(Map.of("questionId", q.get("id").asText(), "optionId", "B"));
        }
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", tStartJson.get("attemptId").asText(), "answers", wrong2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetedOutcome.targets[0].previousStrategy").value("FOUNDATIONAL_CONCEPT"))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].updatedStrategy").value(org.hamcrest.Matchers.not("FOUNDATIONAL_CONCEPT")))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].strategyAdaptationExplanation").isNotEmpty());

        assertThat(strategyHistoryRepository.count()).isEqualTo(1);
        var updatedSession = sessionRepository.findById(UUID.fromString(sessionId)).orElseThrow();
        assertThat(updatedSession.getLinkedReassessmentPlan()).isNotNull();
        assertThat(updatedSession.getLinkedReassessmentPlan().getId().toString()).isEqualTo(planId);
        assertThat(updatedSession.getAfterProficiency()).isNotNull();
    }

    @Test
    void positiveImprovement_afterCompletedSession_recordsComparableImprovementAndAdvancesStrategy() throws Exception {
        Skill skill = skillRepository.findById(skillId).orElseThrow();
        SkillTopic topic = topicRepository.findAll().get(0);
        SkillSubtopic sub = subtopicRepository.findAll().get(0);
        for (int i = 5; i < 8; i++) {
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID()).questionGroupId(UUID.randomUUID()).version(1)
                    .skill(skill).topic(topic).subtopic(sub)
                    .difficulty(Difficulty.EASY)
                    .questionType(QuestionType.MCQ_SINGLE).provenance(QuestionProvenance.CURATED)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("REST Positive Q" + i)
                    .options(List.of(
                            new QuestionOption("A", "Correct"),
                            new QuestionOption("B", "Wrong B"),
                            new QuestionOption("C", "Wrong C"),
                            new QuestionOption("D", "Wrong D")))
                    .correctOptionId("A").explanation("Explanation " + i).active(true).build());
        }

        // 1. Baseline SKILL assessment (0% MEASURED)
        MvcResult start1 = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SKILL", "scopeId", skillId.toString(), "questionCount", 5))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode s1Json = objectMapper.readTree(start1.getResponse().getContentAsString());
        List<Map<String, String>> wrong1 = new ArrayList<>();
        for (JsonNode q : s1Json.get("questions")) {
            wrong1.add(Map.of("questionId", q.get("id").asText(), "optionId", "B"));
        }
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", s1Json.get("attemptId").asText(), "answers", wrong1))))
                .andExpect(status().isOk());

        // 2. Complete a FOUNDATIONAL_CONCEPT learning session BEFORE starting targeted reassessment
        MvcResult sessRes = mockMvc.perform(post("/api/v1/learning-sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "granularity", "SKILL",
                                "conceptId", skillId.toString(),
                                "selectedStrategy", "FOUNDATIONAL_CONCEPT",
                                "curatedResourceId", resourceId.toString(),
                                "availableMinutes", 30))))
                .andExpect(status().isCreated()).andReturn();
        String sessionId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("sessionId").asText();
        mockMvc.perform(patch("/api/v1/learning-sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED", "reportedMinutes", 25))))
                .andExpect(status().isOk());

        // 3. Create & start targeted reassessment, then answer ALL RIGHT ("A") -> comparable improvement!
        MvcResult planRes = mockMvc.perform(post("/api/v1/reassessments/plans")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "questionCount", 3,
                                "targets", List.of(Map.of("granularity", "SKILL", "conceptId", skillId.toString()))))))
                .andExpect(status().isCreated()).andReturn();
        String planId = objectMapper.readTree(planRes.getResponse().getContentAsString()).get("planId").asText();

        MvcResult tStart = mockMvc.perform(post("/api/v1/reassessments/plans/" + planId + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated()).andReturn();
        JsonNode tStartJson = objectMapper.readTree(tStart.getResponse().getContentAsString());
        List<Map<String, String>> rightAnswers = new ArrayList<>();
        for (JsonNode q : tStartJson.get("questions")) {
            rightAnswers.add(Map.of("questionId", q.get("id").asText(), "optionId", "A"));
        }

        // Also create & complete a SECOND session AFTER reassessment started — must NOT be linked to planId!
        MvcResult postSessRes = mockMvc.perform(post("/api/v1/learning-sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", roleId.toString(),
                                "granularity", "SKILL",
                                "conceptId", skillId.toString(),
                                "selectedStrategy", "WORKED_EXAMPLES",
                                "availableMinutes", 20))))
                .andExpect(status().isCreated()).andReturn();
        String postSessionId = objectMapper.readTree(postSessRes.getResponse().getContentAsString()).get("sessionId").asText();
        mockMvc.perform(patch("/api/v1/learning-sessions/" + postSessionId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED", "reportedMinutes", 10))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", tStartJson.get("attemptId").asText(), "answers", rightAnswers))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetedOutcome.targets[0].comparableImprovement").value(true))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].stalledProgress").value(false))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].previousStrategy").value("FOUNDATIONAL_CONCEPT"))
                .andExpect(jsonPath("$.targetedOutcome.targets[0].afterProficiency").value(org.hamcrest.Matchers.greaterThan(0.0)));

        var preSession = sessionRepository.findById(UUID.fromString(sessionId)).orElseThrow();
        var postSession = sessionRepository.findById(UUID.fromString(postSessionId)).orElseThrow();
        assertThat(preSession.getLinkedReassessmentPlan()).isNotNull();
        assertThat(preSession.getLinkedReassessmentPlan().getId().toString()).isEqualTo(planId);
        assertThat(postSession.getLinkedReassessmentPlan()).isNull(); // completed AFTER reassessment start
        assertThat(strategyHistoryRepository.findAll().get(0).getAdaptationReasonCode())
                .isEqualTo("COMPARABLE_IMPROVEMENT_RECORDED");
    }
}
