package com.evolvia.backend.taxonomy;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import com.evolvia.backend.auth.repository.RefreshTokenRepository;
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
import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaxonomyControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private AssessmentAnswerRepository assessmentAnswerRepository;
    @Autowired private AssessmentAttemptRepository assessmentAttemptRepository;
    @Autowired private StudentSkillScoreRepository studentSkillScoreRepository;
    @Autowired private ConceptPrerequisiteRepository conceptPrerequisiteRepository;
    @Autowired private LearningResourceRepository learningResourceRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private SkillSubtopicRepository skillSubtopicRepository;
    @Autowired private SkillTopicRepository skillTopicRepository;
    @Autowired private RoleSkillRepository roleSkillRepository;
    @Autowired private CareerRoleRepository careerRoleRepository;
    @Autowired private SkillRepository skillRepository;

    private String accessToken;
    private UUID javaSkillId;
    private UUID sqlSkillId;
    private UUID roleId;
    private UUID concurrencyTopicId;
    private UUID springTopicId;
    private UUID executorSubtopicId;

    @BeforeEach
    void setUp() throws Exception {
        cleanup();

        Skill sqlSkill = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222201"))
                .name("SQL & Databases")
                .category("Data")
                .build());
        Skill javaSkill = skillRepository.save(Skill.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222202"))
                .name("Java & Spring Boot")
                .category("Backend")
                .build());
        sqlSkillId = sqlSkill.getId();
        javaSkillId = javaSkill.getId();

        CareerRole role = careerRoleRepository.save(CareerRole.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111101"))
                .name("Backend Engineer")
                .description("Designs APIs and databases.")
                .build());
        roleId = role.getId();

        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(roleId, javaSkillId))
                .role(role)
                .skill(javaSkill)
                .weight(new BigDecimal("40.00"))
                .requiredLevel(new BigDecimal("80.00"))
                .build());
        roleSkillRepository.save(RoleSkill.builder()
                .id(new RoleSkillId(roleId, sqlSkillId))
                .role(role)
                .skill(sqlSkill)
                .weight(new BigDecimal("30.00"))
                .requiredLevel(new BigDecimal("75.00"))
                .build());

        SkillTopic springTopic = skillTopicRepository.save(SkillTopic.builder()
                .id(UUID.fromString("60000002-0002-0000-0000-000000000001"))
                .skill(javaSkill)
                .slug("java.spring-persistence")
                .name("Spring Boot & JPA Persistence")
                .description("Spring DI, transactions, and JPA.")
                .learningObjective("Build transactional Spring Data JPA repositories.")
                .difficulty(Difficulty.MEDIUM)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());
        springTopicId = springTopic.getId();

        SkillTopic concurrencyTopic = skillTopicRepository.save(SkillTopic.builder()
                .id(UUID.fromString("60000002-0004-0000-0000-000000000001"))
                .skill(javaSkill)
                .slug("java.concurrency")
                .name("Java Concurrency & Virtual Threads")
                .description("Threads, executors, and synchronization.")
                .learningObjective("Safely coordinate concurrent tasks.")
                .difficulty(Difficulty.HARD)
                .displayOrder(2)
                .active(true)
                .createdAt(Instant.now())
                .build());
        concurrencyTopicId = concurrencyTopic.getId();

        SkillSubtopic executorSubtopic = skillSubtopicRepository.save(SkillSubtopic.builder()
                .id(UUID.fromString("70000002-0004-0001-0000-000000000001"))
                .skill(javaSkill)
                .topic(concurrencyTopic)
                .slug("java.concurrency.executors")
                .name("ExecutorService & Thread Pools")
                .description("Managing bounded thread pools.")
                .learningObjective("Configure bounded executors without thread leaks.")
                .difficulty(Difficulty.MEDIUM)
                .displayOrder(1)
                .active(true)
                .createdAt(Instant.now())
                .build());
        executorSubtopicId = executorSubtopic.getId();

        // Java skill recommends SQL skill; Concurrency topic requires Spring topic? No, Spring requires Concurrency=false; let's test REQUIRED skill edge SQL -> Java
        conceptPrerequisiteRepository.save(ConceptPrerequisite.builder()
                .id(UUID.randomUUID())
                .targetType(ConceptType.SKILL)
                .targetSkill(javaSkill)
                .prerequisiteType(ConceptType.SKILL)
                .prerequisiteSkill(sqlSkill)
                .strength(PrerequisiteStrength.REQUIRED)
                .rationale("SQL fundamentals support Spring JPA persistence.")
                .createdAt(Instant.now())
                .build());

        conceptPrerequisiteRepository.save(ConceptPrerequisite.builder()
                .id(UUID.randomUUID())
                .targetType(ConceptType.TOPIC)
                .targetTopic(concurrencyTopic)
                .prerequisiteType(ConceptType.TOPIC)
                .prerequisiteTopic(springTopic)
                .strength(PrerequisiteStrength.RECOMMENDED)
                .rationale("Understand Spring services before async tuning.")
                .createdAt(Instant.now())
                .build());

        // Broad skill-level resource (topic = null)
        learningResourceRepository.save(LearningResource.builder()
                .id(UUID.fromString("44444444-0002-0001-0000-000000000001"))
                .skill(javaSkill)
                .title("Spring Boot Official Reference")
                .provider("Spring")
                .resourceType(ResourceType.DOCUMENTATION)
                .url("https://docs.spring.io/spring-boot/index.html")
                .difficulty(ResourceDifficulty.MEDIUM)
                .estimatedMinutes(600)
                .topicIdentifier("java.spring-boot-core")
                .learningObjective("Broad multi-topic Spring Boot guide.")
                .active(true)
                .build());

        // Focused topic-level resource
        learningResourceRepository.save(LearningResource.builder()
                .id(UUID.fromString("44444444-0002-0002-0000-000000000001"))
                .skill(javaSkill)
                .topic(concurrencyTopic)
                .subtopic(executorSubtopic)
                .title("Java Concurrency Guide")
                .provider("Baeldung")
                .resourceType(ResourceType.ARTICLE)
                .url("https://www.baeldung.com/java-concurrency")
                .difficulty(ResourceDifficulty.HARD)
                .estimatedMinutes(240)
                .topicIdentifier("java.concurrency")
                .learningObjective("Focused concurrency guide.")
                .active(true)
                .build());

        questionRepository.save(Question.builder()
                .id(UUID.fromString("33333333-0002-0001-0001-000000000001"))
                .skill(javaSkill)
                .topic(concurrencyTopic)
                .subtopic(executorSubtopic)
                .difficulty(Difficulty.MEDIUM)
                .prompt("Which interface executes submitted Runnable tasks asynchronously?")
                .options(List.of(
                        new QuestionOption("A", "ExecutorService"),
                        new QuestionOption("B", "Iterable")
                ))
                .correctOptionId("SECRET_ANSWER_KEY_A")
                .explanation("ExecutorService manages async task submission.")
                .active(true)
                .build());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Taxonomy Student",
                                "email", "taxonomy.student@evolvia.dev",
                                "password", "Password123!"
                        ))))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "taxonomy.student@evolvia.dev",
                                "password", "Password123!"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        accessToken = json.get("accessToken").asText();
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    private void cleanup() {
        conceptPrerequisiteRepository.deleteAll();
        learningResourceRepository.deleteAll();
        assessmentAnswerRepository.deleteAll();
        studentSkillScoreRepository.deleteAll();
        assessmentAttemptRepository.deleteAll();
        questionRepository.deleteAll();
        skillSubtopicRepository.deleteAll();
        skillTopicRepository.deleteAll();
        roleSkillRepository.deleteAll();
        careerRoleRepository.deleteAll();
        skillRepository.deleteAll();
        studentProfileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void unauthenticatedRequests_return401() throws Exception {
        mockMvc.perform(get("/api/v1/skills"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/skills/" + javaSkillId + "/taxonomy"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listSkills_and_getSkillTaxonomy_preserveBroadResourcesAndHonestUnknownMastery() throws Exception {
        mockMvc.perform(get("/api/v1/skills")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Java & Spring Boot"))
                .andExpect(jsonPath("$[0].topicCount").value(2))
                .andExpect(jsonPath("$[0].subtopicCount").value(1))
                .andExpect(jsonPath("$[0].questionCount").value(1))
                .andExpect(jsonPath("$[0].resourceCount").value(2))
                .andExpect(jsonPath("$[0].evidenceStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$[0].score").value(nullValue()));

        mockMvc.perform(get("/api/v1/skills/{skillId}/taxonomy", javaSkillId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Java & Spring Boot"))
                .andExpect(jsonPath("$.evidenceStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$.score").value(nullValue()))
                .andExpect(jsonPath("$.prerequisites", hasSize(1)))
                .andExpect(jsonPath("$.prerequisites[0].strength").value("REQUIRED"))
                .andExpect(jsonPath("$.skillLevelResources", hasSize(1)))
                .andExpect(jsonPath("$.skillLevelResources[0].topicId").value(nullValue()))
                .andExpect(jsonPath("$.topics", hasSize(2)))
                .andExpect(jsonPath("$.topics[0].slug").value("java.spring-persistence"))
                .andExpect(jsonPath("$.topics[1].slug").value("java.concurrency"))
                .andExpect(jsonPath("$.topics[1].masteryStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$.topics[1].subtopics", hasSize(1)))
                .andExpect(jsonPath("$.topics[1].resources", hasSize(1)))
                .andExpect(content().string(not(containsString("SECRET_ANSWER_KEY_A"))));
    }

    @Test
    void getTopicAndSubtopicDetails_returnObjectivesPrerequisitesUnlocksAndResources() throws Exception {
        mockMvc.perform(get("/api/v1/taxonomy/topics/{topicId}", springTopicId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("java.spring-persistence"))
                .andExpect(jsonPath("$.masteryStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$.unlocks", hasSize(1)))
                .andExpect(jsonPath("$.unlocks[0].slug").value("java.concurrency"));

        mockMvc.perform(get("/api/v1/taxonomy/subtopics/{subtopicId}", executorSubtopicId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("java.concurrency.executors"))
                .andExpect(jsonPath("$.questionCount").value(1))
                .andExpect(jsonPath("$.resources", hasSize(1)));
    }

    @Test
    void getCareerTaxonomy_ordersSkillsByRequiredPrerequisitesBeforeWeight() throws Exception {
        // Java has higher weight (40) than SQL (30), but Java REQUIRES SQL, so SQL comes first.
        mockMvc.perform(get("/api/v1/taxonomy/careers/{roleId}", roleId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roleName").value("Backend Engineer"))
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.skills[0].skillName").value("SQL & Databases"))
                .andExpect(jsonPath("$.skills[1].skillName").value("Java & Spring Boot"));
    }

    @Test
    void unknownIds_return404() throws Exception {
        UUID missing = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/skills/{skillId}/taxonomy", missing)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/taxonomy/topics/{topicId}", missing)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/taxonomy/subtopics/{subtopicId}", missing)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/taxonomy/careers/{roleId}", missing)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
    }
}
