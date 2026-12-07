package com.evolvia.backend.competency;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.entity.QuestionReviewStatus;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import com.evolvia.backend.assessment.repository.StudentSubtopicScoreRepository;
import com.evolvia.backend.assessment.repository.StudentTopicScoreRepository;
import com.evolvia.backend.auth.repository.RefreshTokenRepository;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.competency.repository.CompetencyProcessingLogRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyEventRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.competency.service.CompetencyBackfillService;
import com.evolvia.backend.competency.service.CompetencyEvidenceService;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CompetencyControllerAndLifecycleTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private StudentCompetencyEventRepository eventRepository;
    @Autowired private StudentCompetencyProfileRepository competencyProfileRepository;
    @Autowired private CompetencyProcessingLogRepository processingLogRepository;
    @Autowired private StudentSubtopicScoreRepository subtopicScoreRepository;
    @Autowired private StudentTopicScoreRepository topicScoreRepository;
    @Autowired private StudentSkillScoreRepository skillScoreRepository;
    @Autowired private AssessmentAnswerRepository answerRepository;
    @Autowired private AssessmentAttemptRepository attemptRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private SkillSubtopicRepository skillSubtopicRepository;
    @Autowired private SkillTopicRepository skillTopicRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private CompetencyEvidenceService competencyEvidenceService;
    @Autowired private CompetencyBackfillService competencyBackfillService;

    private String tokenA;
    private String tokenB;
    private UUID userAId;
    private UUID skillId;
    private UUID topic1Id;
    private UUID topic2Id;
    private UUID subtopic1Id;

    @BeforeEach
    void setUp() throws Exception {
        cleanup();

        Skill java = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222201"))
                .name("Java")
                .category("Backend")
                .build());
        skillId = java.getId();

        SkillTopic t1 = skillTopicRepository.save(SkillTopic.builder()
                .id(UUID.fromString("66666666-0001-0001-0000-000000000000"))
                .skill(java)
                .slug("java.core")
                .name("Java Core")
                .description("Core Java")
                .learningObjective("Understand core Java")
                .difficulty(Difficulty.EASY)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());
        topic1Id = t1.getId();

        SkillTopic t2 = skillTopicRepository.save(SkillTopic.builder()
                .id(UUID.fromString("66666666-0001-0002-0000-000000000000"))
                .skill(java)
                .slug("java.streams")
                .name("Java Streams")
                .description("Streams")
                .learningObjective("Use streams")
                .difficulty(Difficulty.MEDIUM)
                .displayOrder(2)
                .active(true)
                .createdAt(Instant.now())
                .build());
        topic2Id = t2.getId();

        SkillSubtopic st1 = skillSubtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.fromString("77777777-0001-0001-0001-000000000000"))
                .skill(java)
                .topic(t1)
                .slug("java.core.oop")
                .name("OOP")
                .description("OOP")
                .learningObjective("OOP")
                .difficulty(Difficulty.EASY)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());
        subtopic1Id = st1.getId();

        SkillSubtopic st2 = skillSubtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.fromString("77777777-0001-0002-0001-000000000000"))
                .skill(java)
                .topic(t2)
                .slug("java.streams.map")
                .name("Map & Filter")
                .description("Map")
                .learningObjective("Map")
                .difficulty(Difficulty.HARD)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());

        for (int i = 0; i < 6; i++) {
            SkillTopic topic = i < 3 ? t1 : t2;
            SkillSubtopic sub = i < 3 ? st1 : st2;
            Difficulty diff = i < 3 ? Difficulty.EASY : Difficulty.HARD;
            questionRepository.save(Question.builder()
                    .skill(java)
                    .topic(topic)
                    .subtopic(sub)
                    .difficulty(diff)
                    .prompt("Java Q" + i)
                    .options(List.of(new QuestionOption("A", "Yes"), new QuestionOption("B", "No")))
                    .correctOptionId("A")
                    .explanation("A is right")
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .active(true)
                    .build());
        }

        tokenA = registerLoginAndOnboard("comp-a@evolvia.dev", "Student A");
        tokenB = registerLoginAndOnboard("comp-b@evolvia.dev", "Student B");
        userAId = userRepository.findByEmailIgnoreCase("comp-a@evolvia.dev").orElseThrow().getId();
    }

    @AfterEach
    void cleanup() {
        eventRepository.deleteAll();
        competencyProfileRepository.deleteAll();
        processingLogRepository.deleteAll();
        subtopicScoreRepository.deleteAll();
        topicScoreRepository.deleteAll();
        skillScoreRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        questionRepository.deleteAll();
        skillSubtopicRepository.deleteAll();
        skillTopicRepository.deleteAll();
        skillRepository.deleteAll();
        studentProfileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String registerLoginAndOnboard(String email, String name) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password123!"))))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "college", "COEP",
                                "branch", "CS",
                                "academicYear", 4,
                                "interests", List.of("Backend"),
                                "selfReportedSkills", List.of("Java"),
                                "goals", "Backend Engineer"))))
                .andExpect(status().isOk());
        return token;
    }

    @Test
    void skillSubmission_updatesLongitudinalProfilesAndIsolatesAcrossStudents() throws Exception {
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SKILL",
                                "scopeId", skillId.toString(),
                                "questionCount", 6))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode startJson = objectMapper.readTree(start.getResponse().getContentAsString());
        String attemptId = startJson.get("attemptId").asText();
        List<Map<String, String>> answers = new ArrayList<>();
        for (JsonNode q : startJson.get("questions")) {
            answers.add(Map.of("questionId", q.get("id").asText(), "optionId", "A"));
        }

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("attemptId", attemptId, "answers", answers))))
                .andExpect(status().isOk());

        // Student A overview shows MEASURED Java
        mockMvc.perform(get("/api/v1/competencies/overview")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredSkillsCount").value(1))
                .andExpect(jsonPath("$.skills[0].evidenceStatus").value("MEASURED"))
                .andExpect(jsonPath("$.skills[0].proficiencyBand").value("STRONG_KNOWLEDGE"))
                .andExpect(jsonPath("$.skills[0].proficiencyScore").value(100.0));

        // Skill, Topic, Subtopic endpoints
        mockMvc.perform(get("/api/v1/competencies/skills/" + skillId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.evidenceStatus").value("MEASURED"))
                .andExpect(jsonPath("$.children", hasSize(2)));

        mockMvc.perform(get("/api/v1/competencies/topics/" + topic1Id)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.evidenceStatus").value("MEASURED"))
                .andExpect(jsonPath("$.children", hasSize(1)));

        mockMvc.perform(get("/api/v1/competencies/subtopics/" + subtopic1Id)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.evidenceStatus").value("MEASURED"));

        // Student B remains UNKNOWN with 0 events (strict cross-user isolation)
        mockMvc.perform(get("/api/v1/competencies/overview")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredSkillsCount").value(0))
                .andExpect(jsonPath("$.skills[0].evidenceStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$.recentEvents", hasSize(0)));

        // Unauthenticated -> 401; missing skill -> 404
        mockMvc.perform(get("/api/v1/competencies/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/competencies/skills/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    @Test
    void backfillAndRebuild_areIdempotentAndDeterministic() throws Exception {
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "TOPIC",
                                "scopeId", topic1Id.toString()))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode startJson = objectMapper.readTree(start.getResponse().getContentAsString());
        String attemptId = startJson.get("attemptId").asText();
        List<Map<String, String>> answers = new ArrayList<>();
        for (JsonNode q : startJson.get("questions")) {
            answers.add(Map.of("questionId", q.get("id").asText(), "optionId", "A"));
        }
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("attemptId", attemptId, "answers", answers))))
                .andExpect(status().isOk());

        // Clear competency tables to simulate pre-V1.3 historical data, then verify reconstructionPending flag
        eventRepository.deleteAll();
        competencyProfileRepository.deleteAll();
        processingLogRepository.deleteAll();

        mockMvc.perform(get("/api/v1/competencies/overview")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reconstructionPending").value(true));

        int firstRun = competencyBackfillService.backfillMissingUsers();
        int secondRun = competencyBackfillService.backfillMissingUsers();
        assertThat(firstRun).isEqualTo(1);
        assertThat(secondRun).isEqualTo(0);

        mockMvc.perform(get("/api/v1/competencies/overview")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reconstructionPending").value(false));

        // Rebuild produces identical deterministic counts
        competencyEvidenceService.rebuildForUser(userAId);
        assertThat(competencyProfileRepository.findByUserIdAndAlgorithmVersionAndIsActiveTrue(
                userAId, "EVOLVIA_LONGITUDINAL_V1")).hasSize(3); // 1 skill + 1 topic + 1 subtopic
    }

    @Test
    void concurrentSubmissions_doNotLoseUpdatesOrCorruptProfiles() throws Exception {
        MvcResult s1 = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("scopeType", "TOPIC", "scopeId", topic1Id.toString()))))
                .andExpect(status().isCreated())
                .andReturn();
        MvcResult s2 = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("scopeType", "TOPIC", "scopeId", topic2Id.toString()))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode j1 = objectMapper.readTree(s1.getResponse().getContentAsString());
        JsonNode j2 = objectMapper.readTree(s2.getResponse().getContentAsString());
        String body1 = buildSubmitBody(j1);
        String body2 = buildSubmitBody(j2);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> c1 = () -> mockMvc.perform(post("/api/v1/assessments/submit")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body1))
                    .andReturn().getResponse().getStatus();
            Callable<Integer> c2 = () -> mockMvc.perform(post("/api/v1/assessments/submit")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body2))
                    .andReturn().getResponse().getStatus();
            List<Future<Integer>> futures = pool.invokeAll(List.of(c1, c2));
            assertThat(futures.get(0).get()).isEqualTo(200);
            assertThat(futures.get(1).get()).isEqualTo(200);
        }

        mockMvc.perform(get("/api/v1/competencies/skills/" + skillId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.contributingAttempts").value(2))
                .andExpect(jsonPath("$.profile.distinctQuestionGroups").value(6))
                .andExpect(jsonPath("$.profile.evidenceStatus").value("MEASURED"));

        // Deterministic rebuild after concurrent submissions preserves identical values
        competencyEvidenceService.rebuildForUser(userAId);
        mockMvc.perform(get("/api/v1/competencies/skills/" + skillId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.contributingAttempts").value(2))
                .andExpect(jsonPath("$.profile.distinctQuestionGroups").value(6))
                .andExpect(jsonPath("$.profile.evidenceStatus").value("MEASURED"));
    }

    private String buildSubmitBody(JsonNode startJson) throws Exception {
        List<Map<String, String>> answers = new ArrayList<>();
        for (JsonNode q : startJson.get("questions")) {
            answers.add(Map.of("questionId", q.get("id").asText(), "optionId", "A"));
        }
        return objectMapper.writeValueAsString(Map.of(
                "attemptId", startJson.get("attemptId").asText(),
                "answers", answers));
    }
}
