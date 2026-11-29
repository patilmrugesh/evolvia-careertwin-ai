package com.evolvia.backend.assessment;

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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssessmentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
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

    private UUID roleId;
    private UUID javaQ1Id;
    private UUID javaQ2Id;
    private UUID sqlQ1Id;

    @BeforeEach
    void setUp() {
        cleanDatabase();

        Skill java = skillRepository.save(Skill.builder()
                .id(UUID.randomUUID()).name("Java").category("Backend").build());
        Skill sql = skillRepository.save(Skill.builder()
                .id(UUID.randomUUID()).name("SQL").category("Databases").build());

        CareerRole role = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.randomUUID()).name("Full Stack Developer").description("Builds web apps").build());
        roleId = role.getId();

        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(role.getId(), java.getId()))
                .role(role).skill(java)
                .requiredLevel(new BigDecimal("75.00")).weight(new BigDecimal("60.00"))
                .build());
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(role.getId(), sql.getId()))
                .role(role).skill(sql)
                .requiredLevel(new BigDecimal("70.00")).weight(new BigDecimal("40.00"))
                .build());

        List<QuestionOption> opts = List.of(
                new QuestionOption("a", "Option A"),
                new QuestionOption("b", "Option B")
        );

        Question javaQ1 = questionRepository.save(Question.builder()
                .id(UUID.randomUUID()).skill(java).difficulty(Difficulty.EASY)
                .prompt("Java Q1?").options(opts).correctOptionId("a")
                .explanation("Explanation J1").active(true).build());
        Question javaQ2 = questionRepository.save(Question.builder()
                .id(UUID.randomUUID()).skill(java).difficulty(Difficulty.MEDIUM)
                .prompt("Java Q2?").options(opts).correctOptionId("b")
                .explanation("Explanation J2").active(true).build());
        Question sqlQ1 = questionRepository.save(Question.builder()
                .id(UUID.randomUUID()).skill(sql).difficulty(Difficulty.EASY)
                .prompt("SQL Q1?").options(opts).correctOptionId("a")
                .explanation("Explanation S1").active(true).build());

        javaQ1Id = javaQ1.getId();
        javaQ2Id = javaQ2.getId();
        sqlQ1Id = sqlQ1.getId();
    }

    @AfterEach
    void tearDown() {
        cleanDatabase();
    }

    private void cleanDatabase() {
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
    @DisplayName("Assessment endpoints reject unauthenticated requests with 401")
    void assessmentEndpoints_unauthenticated_return401() throws Exception {
        mockMvc.perform(get("/api/v1/careers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/assessments")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/assessments/start")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /assessments/start requires a completed student profile (409)")
    void startAssessment_withoutProfile_returns409() throws Exception {
        String token = registerAndLogin("noprofile@evolvia.edu", "StrongPassword123!");

        mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":\"" + roleId + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROFILE_REQUIRED"));
    }

    @Test
    @DisplayName("Start & retrieve attempt never leak correctOptionId or explanation")
    void startAndGetAttempt_noAnswerKeyLeakage() throws Exception {
        String token = createStudentWithProfile("safe@evolvia.edu");

        MvcResult startRes = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":\"" + roleId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("STARTED"))
                .andExpect(jsonPath("$.questions", hasSize(3)))
                .andExpect(content().string(not(containsString("correctOptionId"))))
                .andExpect(content().string(not(containsString("Explanation J1"))))
                .andReturn();

        String attemptId = objectMapper.readTree(startRes.getResponse().getContentAsString())
                .get("attemptId").asText();

        mockMvc.perform(get("/api/v1/assessments/" + attemptId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(3)))
                .andExpect(content().string(not(containsString("correctOptionId"))))
                .andExpect(content().string(not(containsString("Explanation S1"))));
    }

    @Test
    @DisplayName("Submit calculates deterministic skill scores for correct, incorrect, and unanswered questions")
    void submitAssessment_scoresCorrectIncorrectAndUnanswered() throws Exception {
        String token = createStudentWithProfile("scorer@evolvia.edu");
        String attemptId = startAttempt(token);

        // Java Q1: correct ("a"), Java Q2: incorrect ("a" instead of "b"), SQL Q1: unanswered (omitted)
        String submitBody = objectMapper.writeValueAsString(Map.of(
                "attemptId", attemptId,
                "answers", List.of(
                        Map.of("questionId", javaQ1Id.toString(), "optionId", "a"),
                        Map.of("questionId", javaQ2Id.toString(), "optionId", "a")
                )
        ));

        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.totalQuestions").value(3))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.unansweredCount").value(1))
                .andExpect(jsonPath("$.overallScore").value(33.33))
                .andExpect(jsonPath("$.skillScores", hasSize(2)))
                .andExpect(jsonPath("$.skillScores[0].skillName").value("Java"))
                .andExpect(jsonPath("$.skillScores[0].score").value(50.00))
                .andExpect(jsonPath("$.skillScores[1].skillName").value("SQL"))
                .andExpect(jsonPath("$.skillScores[1].score").value(0.00))
                .andExpect(jsonPath("$.questionReviews", hasSize(3)));

        // Verify history returns submitted attempt
        mockMvc.perform(get("/api/v1/assessments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].attemptId").value(attemptId))
                .andExpect(jsonPath("$[0].status").value("SUBMITTED"))
                .andExpect(jsonPath("$[0].overallScore").value(33.33));
    }

    @Test
    @DisplayName("Duplicate submission returns 409 and invalid question/option returns 400")
    void submitAssessment_validationAndDuplicatePrevention() throws Exception {
        String token = createStudentWithProfile("dupcheck@evolvia.edu");
        String attemptId = startAttempt(token);

        // Invalid option ID
        String badOption = objectMapper.writeValueAsString(Map.of(
                "attemptId", attemptId,
                "answers", List.of(Map.of("questionId", javaQ1Id.toString(), "optionId", "z"))
        ));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badOption))
                .andExpect(status().isBadRequest());

        // Unassigned question ID
        String badQuestion = objectMapper.writeValueAsString(Map.of(
                "attemptId", attemptId,
                "answers", List.of(Map.of("questionId", UUID.randomUUID().toString(), "optionId", "a"))
        ));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badQuestion))
                .andExpect(status().isBadRequest());

        // Valid submit
        String valid = objectMapper.writeValueAsString(Map.of(
                "attemptId", attemptId,
                "answers", List.of(
                        Map.of("questionId", javaQ1Id.toString(), "optionId", "a"),
                        Map.of("questionId", javaQ2Id.toString(), "optionId", "b"),
                        Map.of("questionId", sqlQ1Id.toString(), "optionId", "a")
                )
        ));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(100.00));

        // Duplicate submit -> 409
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ATTEMPT_ALREADY_SUBMITTED"));
    }

    @Test
    @DisplayName("Cross-user access to another student's attempt returns 404")
    void crossUserAttemptAccess_returns404() throws Exception {
        String tokenA = createStudentWithProfile("ownera@evolvia.edu");
        String tokenB = createStudentWithProfile("otherb@evolvia.edu");
        String attemptA = startAttempt(tokenA);

        mockMvc.perform(get("/api/v1/assessments/" + attemptA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        String submitAsB = objectMapper.writeValueAsString(Map.of(
                "attemptId", attemptA,
                "answers", List.of()
        ));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitAsB))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Repeated assessments preserve historical scores without overwriting prior attempts")
    void repeatedAssessments_preserveHistoricalScores() throws Exception {
        String token = createStudentWithProfile("history@evolvia.edu");

        // Attempt 1: 0% on Java (wrong answers)
        String attempt1 = startAttempt(token);
        String submit1 = objectMapper.writeValueAsString(Map.of(
                "attemptId", attempt1,
                "answers", List.of(
                        Map.of("questionId", javaQ1Id.toString(), "optionId", "b"),
                        Map.of("questionId", javaQ2Id.toString(), "optionId", "a"),
                        Map.of("questionId", sqlQ1Id.toString(), "optionId", "b")
                )
        ));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submit1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(0.00));

        // Attempt 2: 100% on all questions
        String attempt2 = startAttempt(token);
        String submit2 = objectMapper.writeValueAsString(Map.of(
                "attemptId", attempt2,
                "answers", List.of(
                        Map.of("questionId", javaQ1Id.toString(), "optionId", "a"),
                        Map.of("questionId", javaQ2Id.toString(), "optionId", "b"),
                        Map.of("questionId", sqlQ1Id.toString(), "optionId", "a")
                )
        ));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submit2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(100.00));

        // Verify Attempt 1 still has 0.00 and Attempt 2 has 100.00
        mockMvc.perform(get("/api/v1/assessments/" + attempt1 + "/results")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(0.00));

        mockMvc.perform(get("/api/v1/assessments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("Concurrent duplicate submissions allow only one 200 and reject the other with 409")
    void concurrentDuplicateSubmissions_onlyOneSucceeds() throws Exception {
        String token = createStudentWithProfile("concurrent@evolvia.edu");
        String attemptId = startAttempt(token);
        String body = objectMapper.writeValueAsString(Map.of(
                "attemptId", attemptId,
                "answers", List.of(Map.of("questionId", javaQ1Id.toString(), "optionId", "a"))
        ));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Callable<Integer> submitTask = () -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/v1/assessments/submit")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };

        Future<Integer> f1 = pool.submit(submitTask);
        Future<Integer> f2 = pool.submit(submitTask);
        ready.await();
        start.countDown();

        int s1 = f1.get();
        int s2 = f2.get();
        pool.shutdown();

        List<Integer> statuses = List.of(s1, s2).stream().sorted().toList();
        assertEquals(List.of(200, 409), statuses);
    }

    private String createStudentWithProfile(String email) throws Exception {
        String token = registerAndLogin(email, "StrongPassword123!");
        String profileBody = objectMapper.writeValueAsString(Map.of(
                "fullName", "Test Student",
                "college", "NIT Pune",
                "branch", "CS",
                "academicYear", 3,
                "interests", List.of("Full Stack Developer"),
                "selfReportedSkills", List.of("Java"),
                "goals", "Become a software engineer"
        ));
        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody))
                .andExpect(status().isOk());
        return token;
    }

    private String startAttempt(String token) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":\"" + roleId + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("attemptId").asText();
    }

    private String registerAndLogin(String email, String password) throws Exception {
        String reg = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(reg))
                .andExpect(status().isCreated());
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(reg))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsString())
                .get("accessToken").asText();
    }
}
