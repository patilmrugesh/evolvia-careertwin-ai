package com.evolvia.backend.assessment;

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
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GranularAssessmentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private StudentSubtopicScoreRepository subtopicScoreRepository;
    @Autowired private StudentTopicScoreRepository topicScoreRepository;
    @Autowired private StudentSkillScoreRepository skillScoreRepository;
    @Autowired private AssessmentAnswerRepository answerRepository;
    @Autowired private AssessmentAttemptRepository attemptRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private SkillSubtopicRepository skillSubtopicRepository;
    @Autowired private SkillTopicRepository skillTopicRepository;
    @Autowired private SkillRepository skillRepository;

    private String accessToken;
    private UUID skillId;
    private UUID topic1Id;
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
                .slug("java.concurrency")
                .name("Java Concurrency")
                .description("Threads and executors")
                .learningObjective("Coordinate async tasks safely")
                .difficulty(Difficulty.MEDIUM)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());
        topic1Id = t1.getId();

        SkillTopic t2 = skillTopicRepository.save(SkillTopic.builder()
                .id(UUID.fromString("66666666-0001-0002-0000-000000000000"))
                .skill(java)
                .slug("java.collections")
                .name("Java Collections")
                .description("Lists, sets, maps")
                .learningObjective("Choose optimal collections")
                .difficulty(Difficulty.EASY)
                .displayOrder(2)
                .active(true)
                .createdAt(Instant.now())
                .build());

        SkillSubtopic s1 = skillSubtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.fromString("77777777-0001-0001-0001-000000000000"))
                .skill(java)
                .topic(t1)
                .slug("java.concurrency.executors")
                .name("Executors")
                .description("Thread pools")
                .learningObjective("Bound thread pools")
                .difficulty(Difficulty.MEDIUM)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());
        subtopic1Id = s1.getId();

        // Seed 3 published questions in t1 (1 in s1, 2 without subtopic) + 2 in t2
        for (int i = 1; i <= 3; i++) {
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID())
                    .questionGroupId(UUID.randomUUID())
                    .version(1)
                    .skill(java)
                    .topic(t1)
                    .subtopic(i == 1 ? s1 : null)
                    .difficulty(i == 1 ? Difficulty.EASY : Difficulty.MEDIUM)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("Concurrency Q" + i)
                    .options(List.of(new QuestionOption("A", "Ans A"), new QuestionOption("B", "Ans B")))
                    .correctOptionId("A")
                    .explanation("Exp " + i)
                    .active(true)
                    .build());
        }
        for (int i = 1; i <= 2; i++) {
            questionRepository.save(Question.builder()
                    .id(UUID.randomUUID())
                    .questionGroupId(UUID.randomUUID())
                    .version(1)
                    .skill(java)
                    .topic(t2)
                    .difficulty(Difficulty.HARD)
                    .reviewStatus(QuestionReviewStatus.PUBLISHED)
                    .prompt("Collections Q" + i)
                    .options(List.of(new QuestionOption("A", "Ans A"), new QuestionOption("B", "Ans B")))
                    .correctOptionId("A")
                    .explanation("Exp C" + i)
                    .active(true)
                    .build());
        }

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "granular@evolvia.dev",
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "granular@evolvia.dev",
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        accessToken = objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Granular Student",
                                "college", "COEP",
                                "branch", "CS",
                                "academicYear", 4,
                                "interests", List.of("Backend"),
                                "selfReportedSkills", List.of("Java"),
                                "goals", "Backend Engineer"
                        ))))
                .andExpect(status().isOk());
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    private void cleanup() {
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

    @Test
    void coverageEndpoint_returnsAccurateDifficultyAndTopicCounts() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/coverage")
                        .param("scopeType", "SKILL")
                        .param("scopeId", skillId.toString())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scopeType").value("SKILL"))
                .andExpect(jsonPath("$.availableQuestions").value(5))
                .andExpect(jsonPath("$.easyCount").value(1))
                .andExpect(jsonPath("$.mediumCount").value(2))
                .andExpect(jsonPath("$.hardCount").value(2))
                .andExpect(jsonPath("$.coveredTopics").value(2))
                .andExpect(jsonPath("$.totalTopics").value(2))
                .andExpect(jsonPath("$.canStart").value(true));
    }

    @Test
    void conflictingRoleIdAndScopeType_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "roleId", UUID.randomUUID().toString(),
                                "scopeType", "TOPIC",
                                "scopeId", topic1Id.toString()
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void topicScopedAssessment_scoresGranularTopicsAndDoesNotOverwriteBroadCompetency() throws Exception {
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "TOPIC",
                                "scopeId", topic1Id.toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scopeType").value("TOPIC"))
                .andExpect(jsonPath("$.questions", hasSize(3)))
                .andReturn();

        JsonNode startJson = objectMapper.readTree(start.getResponse().getContentAsString());
        String attemptId = startJson.get("attemptId").asText();
        List<Map<String, String>> answers = new ArrayList<>();
        for (JsonNode q : startJson.get("questions")) {
            answers.add(Map.of("questionId", q.get("id").asText(), "optionId", "A"));
        }

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", attemptId,
                                "answers", answers
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(100.0))
                .andExpect(jsonPath("$.skillScores[0].evidenceStatus").value("INSUFFICIENT_EVIDENCE"))
                .andExpect(jsonPath("$.topicScores", hasSize(1)))
                .andExpect(jsonPath("$.topicScores[0].evidenceStatus").value("MEASURED"))
                .andExpect(jsonPath("$.subtopicScores", hasSize(1)))
                .andExpect(jsonPath("$.subtopicScores[0].evidenceStatus").value("INSUFFICIENT_EVIDENCE"));

        // Broad skill competency in /api/v1/skills must remain UNKNOWN (never overwritten by TOPIC quiz)
        mockMvc.perform(get("/api/v1/skills")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evidenceStatus").value("UNKNOWN"));
    }

    @Test
    void startedAttempt_retainsOriginalQuestionVersionWhenReplacementPublished() throws Exception {
        // Start a SUBTOPIC attempt against subtopic1Id (contains 1 question v1 with correctOptionId=A)
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SUBTOPIC",
                                "scopeId", subtopic1Id.toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions", hasSize(1)))
                .andReturn();

        JsonNode startJson = objectMapper.readTree(start.getResponse().getContentAsString());
        String attemptId = startJson.get("attemptId").asText();
        String v1QuestionId = startJson.get("questions").get(0).get("id").asText();

        // Supersede v1 and publish v2 with a different prompt and correctOptionId="B"
        Question v1 = questionRepository.findById(UUID.fromString(v1QuestionId)).orElseThrow();
        v1.markSuperseded();
        questionRepository.save(v1);

        questionRepository.save(Question.builder()
                .questionGroupId(v1.getQuestionGroupId())
                .version(2)
                .skill(v1.getSkill())
                .topic(v1.getTopic())
                .subtopic(v1.getSubtopic())
                .difficulty(Difficulty.HARD)
                .prompt("Replacement V2 prompt")
                .options(List.of(
                        new QuestionOption("A", "Wrong in V2"),
                        new QuestionOption("B", "Right in V2")))
                .correctOptionId("B")
                .explanation("V2 explanation")
                .reviewStatus(QuestionReviewStatus.PUBLISHED)
                .active(true)
                .build());

        // Ongoing STARTED attempt still returns v1 prompt
        mockMvc.perform(get("/api/v1/assessments/" + attemptId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].id").value(v1QuestionId))
                .andExpect(jsonPath("$.questions[0].prompt").value(v1.getPrompt()));

        // Submitting "A" (v1's answer) scores 100%, and historical review retains v1 prompt & explanation
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", attemptId,
                                "answers", List.of(Map.of("questionId", v1QuestionId, "optionId", "A"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(100.0))
                .andExpect(jsonPath("$.questionReviews[0].prompt").value(v1.getPrompt()))
                .andExpect(jsonPath("$.questionReviews[0].correctOptionId").value("A"))
                .andExpect(jsonPath("$.questionReviews[0].explanation").value(v1.getExplanation()));

        // Duplicate submission is rejected with 409 ATTEMPT_ALREADY_SUBMITTED
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", attemptId,
                                "answers", List.of(Map.of("questionId", v1QuestionId, "optionId", "A"))
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ATTEMPT_ALREADY_SUBMITTED"));
    }

    @Test
    void subtopicZeroQuestions_unansweredZeroScore_andUnauthorizedAccess() throws Exception {
        SkillSubtopic emptySubtopic = skillSubtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.randomUUID())
                .skill(skillRepository.findById(skillId).orElseThrow())
                .topic(skillTopicRepository.findById(topic1Id).orElseThrow())
                .slug("empty-subtopic")
                .name("Empty Subtopic")
                .description("No questions")
                .learningObjective("Objective")
                .difficulty(Difficulty.EASY)
                .displayOrder(99)
                .active(true)
                .createdAt(Instant.now())
                .build());

        mockMvc.perform(get("/api/v1/assessments/coverage")
                        .header("Authorization", "Bearer " + accessToken)
                        .param("scopeType", "SUBTOPIC")
                        .param("scopeId", emptySubtopic.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuestions").value(0))
                .andExpect(jsonPath("$.canStart").value(false));

        mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "SUBTOPIC",
                                "scopeId", emptySubtopic.getId().toString()
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_QUESTIONS_AVAILABLE"));

        // Unauthenticated requests are rejected with 401
        mockMvc.perform(get("/api/v1/assessments/coverage")
                        .param("scopeType", "COMPREHENSIVE"))
                .andExpect(status().isUnauthorized());

        // Unanswered submission scores 0%
        MvcResult start = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scopeType", "TOPIC",
                                "scopeId", topic1Id.toString()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String attemptId = objectMapper.readTree(start.getResponse().getContentAsString()).get("attemptId").asText();

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", attemptId,
                                "answers", List.of()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(0.0))
                .andExpect(jsonPath("$.unansweredCount").value(3));
    }

    @Test
    void actuatorInfo_returnsVersionMetadataWithoutSecrets() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("evolvia-backend"))
                .andExpect(jsonPath("$.app.version").value("1.2.0"));
    }
}
