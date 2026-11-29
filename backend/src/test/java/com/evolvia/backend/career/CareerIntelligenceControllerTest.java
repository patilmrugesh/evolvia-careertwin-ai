package com.evolvia.backend.career;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CareerIntelligenceControllerTest {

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

    private UUID fullStackRoleId;
    private UUID aiRoleId;
    private UUID javaSkillId;
    private UUID pythonSkillId;
    private UUID sqlSkillId;
    private UUID javaQId;
    private UUID pythonQId;
    private UUID sqlQId;

    @BeforeEach
    void setUp() {
        cleanDatabase();

        Skill java = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222201"))
                .name("Java").category("Backend").build());
        Skill python = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222206"))
                .name("Python").category("Programming").build());
        Skill sql = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222205"))
                .name("SQL").category("Databases").build());

        javaSkillId = java.getId();
        pythonSkillId = python.getId();
        sqlSkillId = sql.getId();

        CareerRole fullStack = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111101"))
                .name("Full Stack Developer").description("Full stack apps").build());
        CareerRole aiMl = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111102"))
                .name("AI/ML Engineer").description("ML pipelines").build());

        fullStackRoleId = fullStack.getId();
        aiRoleId = aiMl.getId();

        // Full Stack: Java 70%, SQL 30%
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(fullStack.getId(), java.getId())).role(fullStack).skill(java)
                .requiredLevel(new BigDecimal("80.00")).weight(new BigDecimal("70.00")).build());
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(fullStack.getId(), sql.getId())).role(fullStack).skill(sql)
                .requiredLevel(new BigDecimal("70.00")).weight(new BigDecimal("30.00")).build());

        // AI/ML: Python 70%, SQL 30%
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(aiMl.getId(), python.getId())).role(aiMl).skill(python)
                .requiredLevel(new BigDecimal("80.00")).weight(new BigDecimal("70.00")).build());
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(aiMl.getId(), sql.getId())).role(aiMl).skill(sql)
                .requiredLevel(new BigDecimal("70.00")).weight(new BigDecimal("30.00")).build());

        List<QuestionOption> opts = List.of(
                new QuestionOption("a", "Correct"),
                new QuestionOption("b", "Wrong")
        );

        javaQId = questionRepository.save(Question.builder()
                .id(UUID.randomUUID()).skill(java).difficulty(Difficulty.EASY)
                .prompt("Java Q?").options(opts).correctOptionId("a").explanation("J exp").active(true).build()).getId();
        pythonQId = questionRepository.save(Question.builder()
                .id(UUID.randomUUID()).skill(python).difficulty(Difficulty.EASY)
                .prompt("Python Q?").options(opts).correctOptionId("a").explanation("P exp").active(true).build()).getId();
        sqlQId = questionRepository.save(Question.builder()
                .id(UUID.randomUUID()).skill(sql).difficulty(Difficulty.EASY)
                .prompt("SQL Q?").options(opts).correctOptionId("a").explanation("S exp").active(true).build()).getId();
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
    @DisplayName("Recommendations and skill-gaps reject unauthorized requests with 401")
    void endpoints_unauthorized_return401() throws Exception {
        mockMvc.perform(get("/api/v1/recommendations")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/skill-gaps/" + fullStackRoleId)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Student with no assessment history (even with self-reported skills) gets INSUFFICIENT_EVIDENCE and null match")
    void noAssessmentHistory_andIncompleteAttempt_returnInsufficientEvidence() throws Exception {
        String token = createStudentWithProfile("nohistory@evolvia.edu", List.of("Full Stack Developer"));

        // Self-reported skills in profile must NOT count as measured competencies
        mockMvc.perform(get("/api/v1/recommendations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAnyMeasuredSkills").value(false))
                .andExpect(jsonPath("$.recommendations", hasSize(2)))
                .andExpect(jsonPath("$.recommendations[0].measuredMatch").value(nullValue()))
                .andExpect(jsonPath("$.recommendations[0].assessmentCoverage").value(0.00))
                .andExpect(jsonPath("$.recommendations[0].evidenceStatus").value("INSUFFICIENT_EVIDENCE"));

        // Start an attempt but do NOT submit it -> still excluded
        startAttempt(token, null);

        mockMvc.perform(get("/api/v1/recommendations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAnyMeasuredSkills").value(false))
                .andExpect(jsonPath("$.recommendations[0].measuredMatch").value(nullValue()));

        mockMvc.perform(get("/api/v1/skill-gaps/" + fullStackRoleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredMatch").value(nullValue()))
                .andExpect(jsonPath("$.unassessedCount").value(2))
                .andExpect(jsonPath("$.skills[0].status").value("UNKNOWN"))
                .andExpect(jsonPath("$.skills[0].gap").value(nullValue()))
                .andExpect(jsonPath("$.skills[0].priority").value(nullValue()));
    }

    @Test
    @DisplayName("Latest score per skill wins across attempts while preserving history and isolating users")
    void latestScoreAcrossAttempts_andCrossUserIsolation() throws Exception {
        String tokenA = createStudentWithProfile("alice@evolvia.edu", List.of("Full Stack Developer"));
        String tokenB = createStudentWithProfile("bob@evolvia.edu", List.of("AI/ML Engineer"));

        // Alice Attempt 1: 0% on Full Stack (Java wrong, SQL wrong)
        String attempt1 = startAttempt(tokenA, fullStackRoleId);
        submitAttempt(tokenA, attempt1, Map.of(javaQId, "b", sqlQId, "b"));

        mockMvc.perform(get("/api/v1/skill-gaps/" + fullStackRoleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredMatch").value(0.00))
                .andExpect(jsonPath("$.needsImprovementCount").value(2));

        // Alice Attempt 2: 100% on Java and SQL -> latest score becomes 100%, Attempt 1 stays 0% in history
        String attempt2 = startAttempt(tokenA, fullStackRoleId);
        submitAttempt(tokenA, attempt2, Map.of(javaQId, "a", sqlQId, "a"));

        mockMvc.perform(get("/api/v1/skill-gaps/" + fullStackRoleId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredMatch").value(100.00))
                .andExpect(jsonPath("$.requirementMetCount").value(2))
                .andExpect(jsonPath("$.skills[0].sourceAttemptId").value(attempt2));

        // Historical Attempt 1 still preserves 0%
        mockMvc.perform(get("/api/v1/assessments/" + attempt1 + "/results")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(0.00));

        // Bob (with no submitted attempts) must NOT see Alice's scores
        mockMvc.perform(get("/api/v1/recommendations")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAnyMeasuredSkills").value(false));
    }

    @Test
    @DisplayName("Two students with different assessment results receive different top career rankings")
    void twoStudents_differentResults_receiveDifferentRankings() throws Exception {
        String fullStackStudent = createStudentWithProfile("fs@evolvia.edu", List.of("Full Stack Developer"));
        String aiStudent = createStudentWithProfile("ai@evolvia.edu", List.of("AI/ML Engineer"));

        // Full Stack student takes comprehensive assessment: Java=a (100), SQL=a (100), Python=b (0)
        String fsAttempt = startAttempt(fullStackStudent, null);
        submitAttempt(fullStackStudent, fsAttempt, Map.of(javaQId, "a", sqlQId, "a", pythonQId, "b"));

        // AI/ML student takes comprehensive assessment: Python=a (100), SQL=a (100), Java=b (0)
        String aiAttempt = startAttempt(aiStudent, null);
        submitAttempt(aiStudent, aiAttempt, Map.of(javaQId, "b", sqlQId, "a", pythonQId, "a"));

        MvcResult fsRecs = mockMvc.perform(get("/api/v1/recommendations")
                        .header("Authorization", "Bearer " + fullStackStudent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].roleName").value("Full Stack Developer"))
                .andExpect(jsonPath("$.recommendations[0].rank").value(1))
                .andExpect(jsonPath("$.recommendations[0].measuredMatch").value(100.00))
                .andExpect(jsonPath("$.recommendations[0].interestAligned").value(true))
                .andReturn();

        MvcResult aiRecs = mockMvc.perform(get("/api/v1/recommendations")
                        .header("Authorization", "Bearer " + aiStudent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].roleName").value("AI/ML Engineer"))
                .andExpect(jsonPath("$.recommendations[0].rank").value(1))
                .andExpect(jsonPath("$.recommendations[0].measuredMatch").value(100.00))
                .andReturn();

        String fsTop = objectMapper.readTree(fsRecs.getResponse().getContentAsString())
                .get("recommendations").get(0).get("roleId").asText();
        String aiTop = objectMapper.readTree(aiRecs.getResponse().getContentAsString())
                .get("recommendations").get(0).get("roleId").asText();
        assertNotEquals(fsTop, aiTop);
    }

    @Test
    @DisplayName("Invalid career role returns 404 and invalid UUID returns 400")
    void invalidRole_returns404Or400() throws Exception {
        String token = createStudentWithProfile("invalidrole@evolvia.edu", List.of("AI"));

        mockMvc.perform(get("/api/v1/skill-gaps/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROLE_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/skill-gaps/not-a-uuid")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    private String createStudentWithProfile(String email, List<String> interests) throws Exception {
        String reg = objectMapper.writeValueAsString(Map.of("email", email, "password", "StrongPassword123!"));
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(reg)).andExpect(status().isCreated());
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(reg)).andExpect(status().isOk()).andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();

        String profile = objectMapper.writeValueAsString(Map.of(
                "fullName", "Student",
                "college", "COEP",
                "branch", "CS",
                "academicYear", 3,
                "interests", interests,
                "selfReportedSkills", List.of("Java", "Python", "SQL"),
                "goals", "Build software"
        ));
        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(profile))
                .andExpect(status().isOk());
        return token;
    }

    private String startAttempt(String token, UUID roleId) throws Exception {
        String body = roleId == null ? "{}" : "{\"roleId\":\"" + roleId + "\"}";
        MvcResult res = mockMvc.perform(post("/api/v1/assessments/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("attemptId").asText();
    }

    private void submitAttempt(String token, String attemptId, Map<UUID, String> answersMap) throws Exception {
        List<Map<String, String>> answers = new ArrayList<>();
        answersMap.forEach((qId, opt) -> answers.add(Map.of("questionId", qId.toString(), "optionId", opt)));
        String body = objectMapper.writeValueAsString(Map.of("attemptId", attemptId, "answers", answers));
        mockMvc.perform(post("/api/v1/assessments/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }
}

