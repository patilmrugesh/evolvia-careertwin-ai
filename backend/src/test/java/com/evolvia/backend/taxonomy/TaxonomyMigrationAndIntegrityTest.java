package com.evolvia.backend.taxonomy;

import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService.ConceptKey;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService.DependencyEdge;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
})
class TaxonomyMigrationAndIntegrityTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("evolvia_test")
            .withUsername("evolvia_test")
            .withPassword("evolvia_test");

    @DynamicPropertySource
    static void registerDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private SkillTopicRepository skillTopicRepository;
    @Autowired private SkillSubtopicRepository skillSubtopicRepository;
    @Autowired private ConceptPrerequisiteRepository conceptPrerequisiteRepository;
    @Autowired private PrerequisiteGraphService prerequisiteGraphService;

    @Test
    @Order(1)
    void freshPostgres16Migration_seedsExpectedCountsAndValidAcyclicDag() {
        Integer skillCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM skills", Integer.class);
        Integer roleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM career_roles", Integer.class);
        Integer questionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM questions WHERE review_status = 'PUBLISHED' AND active = true", Integer.class);
        Integer totalQuestionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM questions", Integer.class);
        Integer resourceCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM learning_resources", Integer.class);
        Integer mappedResourceCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM learning_resources WHERE topic_id IS NOT NULL", Integer.class);
        Integer mappedQuestionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM questions WHERE review_status = 'PUBLISHED' AND topic_id IS NOT NULL AND subtopic_id IS NOT NULL", Integer.class);

        assertThat(skillCount).isEqualTo(10);
        assertThat(roleCount).isEqualTo(3);
        assertThat(questionCount).isEqualTo(160);
        assertThat(totalQuestionCount).isEqualTo(400);
        assertThat(resourceCount).isEqualTo(32);
        assertThat(mappedResourceCount).isEqualTo(18);
        assertThat(mappedQuestionCount).isEqualTo(160);

        Integer minPerTopic = jdbcTemplate.queryForObject(
                "SELECT MIN(cnt) FROM (SELECT COUNT(q.id) AS cnt FROM skill_topics st LEFT JOIN questions q ON q.topic_id = st.id AND q.review_status = 'PUBLISHED' GROUP BY st.id) t",
                Integer.class);
        assertThat(minPerTopic).isEqualTo(4);

        assertThat(skillTopicRepository.countByActiveTrue()).isEqualTo(40);
        assertThat(skillSubtopicRepository.countByActiveTrue()).isEqualTo(120);

        List<ConceptPrerequisite> prereqs = conceptPrerequisiteRepository.findAllWithConcepts();
        assertThat(prereqs).hasSize(39);

        List<ConceptKey> nodes = new ArrayList<>();
        for (SkillTopic topic : skillTopicRepository.findByActiveTrueOrderBySkillIdAscDisplayOrderAsc()) {
            nodes.add(new ConceptKey(ConceptType.TOPIC, topic.getId()));
        }
        for (SkillSubtopic subtopic : skillSubtopicRepository.findByActiveTrueOrderByTopicIdAscDisplayOrderAsc()) {
            nodes.add(new ConceptKey(ConceptType.SUBTOPIC, subtopic.getId()));
        }
        List<DependencyEdge> edges = prereqs.stream()
                .map(cp -> new DependencyEdge(
                        new ConceptKey(cp.getTargetType(), cp.resolveTargetId()),
                        new ConceptKey(cp.getPrerequisiteType(), cp.resolvePrerequisiteId()),
                        cp.getStrength()
                ))
                .toList();

        prerequisiteGraphService.validateAcyclic(nodes, edges);
    }

    @Test
    @Order(2)
    void databaseConstraints_rejectInvalidHierarchyDanglingRefsDuplicatesAndSelfLoops() {
        UUID skillJava = UUID.fromString("22222222-2222-2222-2222-222222222201");
        UUID skillJs = UUID.fromString("22222222-2222-2222-2222-222222222202");
        UUID javaTopicId = jdbcTemplate.queryForObject(
                "SELECT id FROM skill_topics WHERE slug = 'java.concurrency'", UUID.class);
        UUID jsTopicId = jdbcTemplate.queryForObject(
                "SELECT id FROM skill_topics WHERE slug = 'js.fundamentals'", UUID.class);

        // 1. Cross-skill topic mismatch on questions rejected by composite FK (via DRAFT insert)
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO questions (
                    id, question_group_id, version, skill_id, topic_id, difficulty,
                    prompt, options, correct_option_id, explanation, review_status, active
                ) VALUES (?, ?, 1, ?, ?, 'EASY', 'Cross-skill', '[{"id":"A","text":"A"}]'::jsonb, 'A', 'Exp', 'DRAFT', true)
                """,
                UUID.randomUUID(), UUID.randomUUID(), skillJava, jsTopicId
        )).hasMessageContaining("fk_questions_topic_skill");

        // 2. Duplicate topic slug rejected
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO skill_topics (id, skill_id, slug, name, description, learning_objective, difficulty, display_order)
                VALUES (?, ?, 'java.concurrency', 'Dup', 'Desc', 'Obj', 'EASY', 99)
                """,
                UUID.randomUUID(), skillJava
        )).hasMessageContaining("uq_skill_topics_slug");

        // 3. Dangling / non-existent prerequisite topic FK rejected
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO concept_prerequisites (
                    id, target_type, target_topic_id, prerequisite_type, prerequisite_topic_id, strength, rationale
                ) VALUES (?, 'TOPIC', ?, 'TOPIC', ?, 'REQUIRED', 'Invalid target')
                """,
                UUID.randomUUID(), javaTopicId, UUID.randomUUID()
        )).hasMessageContaining("fk_prereq_source_topic");

        // 4. Polymorphic XOR violation (SKILL type with topic_id populated) rejected by CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO concept_prerequisites (
                    id, target_type, target_skill_id, target_topic_id, prerequisite_type, prerequisite_skill_id, strength, rationale
                ) VALUES (?, 'SKILL', ?, ?, 'SKILL', ?, 'REQUIRED', 'XOR violation')
                """,
                UUID.randomUUID(), skillJava, javaTopicId, skillJs
        )).hasMessageContaining("chk_prereq_target_xor");

        // 5. Self-loop prerequisite rejected by CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO concept_prerequisites (
                    id, target_type, target_topic_id, prerequisite_type, prerequisite_topic_id, strength, rationale
                ) VALUES (?, 'TOPIC', ?, 'TOPIC', ?, 'REQUIRED', 'Self loop')
                """,
                UUID.randomUUID(), javaTopicId, javaTopicId
        )).hasMessageContaining("chk_prereq_no_self_loop");

        // 6. Non-null subtopic_id with null topic_id rejected by CHECK (PostgreSQL MATCH SIMPLE guard)
        UUID javaSubtopicId = jdbcTemplate.queryForObject(
                "SELECT id FROM skill_subtopics WHERE topic_id = ? ORDER BY display_order LIMIT 1",
                UUID.class, javaTopicId);
        UUID otherJavaTopicId = jdbcTemplate.queryForObject(
                "SELECT id FROM skill_topics WHERE skill_id = ? AND id <> ? ORDER BY display_order LIMIT 1",
                UUID.class, skillJava, javaTopicId);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO questions (
                    id, question_group_id, version, skill_id, topic_id, subtopic_id, difficulty,
                    prompt, options, correct_option_id, explanation, review_status, active
                ) VALUES (?, ?, 1, ?, NULL, ?, 'EASY', 'Null topic', '[{"id":"A","text":"A"}]'::jsonb, 'A', 'Exp', 'DRAFT', true)
                """,
                UUID.randomUUID(), UUID.randomUUID(), skillJava, javaSubtopicId
        )).hasMessageContaining("chk_questions_hierarchy");

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE learning_resources SET topic_id = NULL, subtopic_id = ? WHERE skill_id = ? AND id = (SELECT id FROM learning_resources WHERE skill_id = ? LIMIT 1)",
                javaSubtopicId, skillJava, skillJava
        )).hasMessageContaining("chk_learning_resources_hierarchy");

        // 7. Cross-topic subtopic mismatch rejected by composite FK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO questions (
                    id, question_group_id, version, skill_id, topic_id, subtopic_id, difficulty,
                    prompt, options, correct_option_id, explanation, review_status, active
                ) VALUES (?, ?, 1, ?, ?, ?, 'EASY', 'Cross-topic', '[{"id":"A","text":"A"}]'::jsonb, 'A', 'Exp', 'DRAFT', true)
                """,
                UUID.randomUUID(), UUID.randomUUID(), skillJava, otherJavaTopicId, javaSubtopicId
        )).hasMessageContaining("fk_questions_subtopic_hierarchy");

        // 8. Duplicate prerequisite edge (with nullable columns) rejected by unique expression index
        var existingTopicEdge = jdbcTemplate.queryForMap(
                "SELECT target_topic_id, prerequisite_topic_id FROM concept_prerequisites WHERE target_type = 'TOPIC' AND prerequisite_type = 'TOPIC' LIMIT 1");
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO concept_prerequisites (
                    id, target_type, target_topic_id, prerequisite_type, prerequisite_topic_id, strength, rationale
                ) VALUES (?, 'TOPIC', ?, 'TOPIC', ?, 'RECOMMENDED', 'Duplicate edge')
                """,
                UUID.randomUUID(),
                existingTopicEdge.get("target_topic_id"),
                existingTopicEdge.get("prerequisite_topic_id")
        )).hasMessageContaining("uq_concept_prerequisites_edge");

        // 9. Historical question content immutability enforced by DB trigger (PUBLISHED -> SUPERSEDED -> ARCHIVED)
        UUID existingQId = UUID.fromString("33333333-0001-0001-0001-000000000001");
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE questions SET prompt = 'Tampered prompt' WHERE id = ?",
                existingQId
        )).hasMessageContaining("Historical question content and taxonomy are immutable");

        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM questions WHERE id = ?",
                existingQId
        )).hasMessageContaining("cannot be deleted");

        // 10. At most one PUBLISHED version per question_group_id enforced by partial unique index
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO questions (
                    id, question_group_id, version, skill_id, topic_id, difficulty,
                    prompt, options, correct_option_id, explanation, review_status, active
                ) VALUES (?, ?, 2, ?, ?, 'EASY', 'V2', '[{"id":"A","text":"A"}]'::jsonb, 'A', 'Exp', 'PUBLISHED', true)
                """,
                UUID.randomUUID(), existingQId, skillJava, javaTopicId
        )).hasMessageContaining("uq_questions_group_published");

        // 11. Transitioning a fresh question PUBLISHED -> SUPERSEDED -> ARCHIVED keeps all content/taxonomy immutable and forbids DELETE or re-publish
        UUID lifecycleQId = UUID.randomUUID();
        jdbcTemplate.update(
                """
                INSERT INTO questions (
                    id, question_group_id, version, skill_id, topic_id, difficulty,
                    prompt, options, correct_option_id, explanation, review_status, active
                ) VALUES (?, ?, 1, ?, ?, 'EASY', 'Lifecycle Q', '[{"id":"A","text":"A"}]'::jsonb, 'A', 'Exp', 'PUBLISHED', true)
                """,
                lifecycleQId, lifecycleQId, skillJava, javaTopicId
        );
        jdbcTemplate.update("UPDATE questions SET review_status = 'SUPERSEDED' WHERE id = ?", lifecycleQId);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE questions SET explanation = 'Tampered explanation' WHERE id = ?",
                lifecycleQId
        )).hasMessageContaining("Historical question content and taxonomy are immutable");
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE questions SET review_status = 'PUBLISHED' WHERE id = ?",
                lifecycleQId
        )).hasMessageContaining("cannot be re-published");

        jdbcTemplate.update("UPDATE questions SET review_status = 'ARCHIVED' WHERE id = ?", lifecycleQId);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE questions SET correct_option_id = 'B' WHERE id = ?",
                lifecycleQId
        )).hasMessageContaining("Historical question content and taxonomy are immutable");
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE questions SET review_status = 'PUBLISHED' WHERE id = ?",
                lifecycleQId
        )).hasMessageContaining("cannot be re-published");
        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM questions WHERE id = ?",
                lifecycleQId
        )).hasMessageContaining("cannot be deleted");

        // 11. Assessment attempt XOR scope check rejects invalid combinations
        UUID testUserId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO users (id, email, password_hash, role) VALUES (?, 'scopechk@evolvia.dev', '$2a$10$hash', 'STUDENT')",
                testUserId);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO assessment_attempts (id, user_id, scope_type, target_skill_id, target_topic_id, status) VALUES (?, ?, 'SKILL', ?, ?, 'STARTED')",
                UUID.randomUUID(), testUserId, skillJava, javaTopicId
        )).hasMessageContaining("chk_assessment_attempts_scope_xor");

        // 12. V13 competency profile XOR check rejects invalid concept granularity combinations
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO student_competency_profiles (
                    id, user_id, granularity, skill_id, topic_id, evidence_status, proficiency_band, trend
                ) VALUES (?, ?, 'SKILL', ?, ?, 'UNKNOWN', 'UNVERIFIED', 'INSUFFICIENT_HISTORY')
                """,
                UUID.randomUUID(), testUserId, skillJava, javaTopicId
        )).hasMessageContaining("chk_competency_profile_concept_xor");

        jdbcTemplate.update("DELETE FROM users WHERE id = ?", testUserId);
    }

    @Test
    void existingV1DatabaseUpgrade_preservesRepresentativeStudentDataAcrossV7ToV9() throws SQLException {
        try (PostgreSQLContainer<?> upgradeDb = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("evolvia_upgrade")
                .withUsername("evolvia_test")
                .withPassword("evolvia_test")) {
            upgradeDb.start();

            // 1. Migrate only up to V6 (V1.0.0 state)
            Flyway v1Flyway = Flyway.configure()
                    .dataSource(upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword())
                    .locations("classpath:db/migration")
                    .target("6")
                    .load();
            v1Flyway.migrate();

            UUID studentId = UUID.randomUUID();
            UUID attemptId = UUID.randomUUID();
            UUID roadmapId = UUID.randomUUID();

            // 2. Insert representative V1.0 student data
            try (Connection conn = DriverManager.getConnection(
                    upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword());
                 Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("""
                        INSERT INTO users (id, email, password_hash, role)
                        VALUES ('%s', 'v1student@evolvia.dev', '$2a$10$hash', 'STUDENT')
                        """.formatted(studentId));
                stmt.executeUpdate("""
                        INSERT INTO student_profiles (user_id, full_name, college, branch, academic_year, interests, self_reported_skills, goals)
                        VALUES ('%s', 'V1 Student', 'COEP', 'CS', 4, '["Backend"]'::jsonb, '["Java"]'::jsonb, 'Backend Engineer')
                        """.formatted(studentId));
                stmt.executeUpdate("""
                        INSERT INTO assessment_attempts (id, user_id, role_id, status, submitted_at)
                        VALUES ('%s', '%s', '11111111-1111-1111-1111-111111111101', 'SUBMITTED', NOW())
                        """.formatted(attemptId, studentId));
                stmt.executeUpdate("""
                        INSERT INTO student_skill_scores (attempt_id, skill_id, score, question_count)
                        VALUES ('%s', '22222222-2222-2222-2222-222222222201', 80.00, 6)
                        """.formatted(attemptId));
                stmt.executeUpdate("""
                        INSERT INTO roadmaps (id, user_id, role_id, status, generation_basis, total_tasks, completed_tasks, weekly_hours)
                        VALUES ('%s', '%s', '11111111-1111-1111-1111-111111111101', 'ACTIVE', 'INITIAL', 1, 0, 10)
                        """.formatted(roadmapId, studentId));
                stmt.executeUpdate("""
                        INSERT INTO refresh_tokens (id, user_id, token_hash, family_id, expires_at)
                        VALUES ('%s', '%s', 'abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789', '%s', NOW() + INTERVAL '7 days')
                        """.formatted(UUID.randomUUID(), studentId, UUID.randomUUID()));
            }

            // 3. Upgrade to V9 (V1.1 state)
            Flyway v11Flyway = Flyway.configure()
                    .dataSource(upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword())
                    .locations("classpath:db/migration")
                    .load();
            v11Flyway.migrate();

            // 4. Verify student data & new taxonomy both intact
            try (Connection conn = DriverManager.getConnection(
                    upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword());
                 Statement stmt = conn.createStatement()) {
                var rsScore = stmt.executeQuery(
                        "SELECT score FROM student_skill_scores WHERE attempt_id = '" + attemptId + "'");
                assertThat(rsScore.next()).isTrue();
                assertThat(rsScore.getBigDecimal(1)).isEqualByComparingTo("80.00");

                var rsToken = stmt.executeQuery(
                        "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = '" + studentId + "'");
                assertThat(rsToken.next()).isTrue();
                assertThat(rsToken.getInt(1)).isEqualTo(1);

                var rsTopics = stmt.executeQuery("SELECT COUNT(*) FROM skill_topics");
                assertThat(rsTopics.next()).isTrue();
                assertThat(rsTopics.getInt(1)).isEqualTo(40);

                var rsCompetencyTable = stmt.executeQuery("SELECT COUNT(*) FROM student_competency_profiles");
                assertThat(rsCompetencyTable.next()).isTrue();
            }
        }
    }

    @Test
    void upgradeFromV12ToV17_preservesHistoricalAttemptsAndExpandsQuestionCatalogueTo400() {
        try (PostgreSQLContainer<?> upgradeDb = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("evolvia_v12_to_v17")
                .withUsername("evolvia_test")
                .withPassword("evolvia_test")) {
            upgradeDb.start();
            Flyway v12Flyway = Flyway.configure()
                    .dataSource(upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword())
                    .locations("classpath:db/migration")
                    .target("12")
                    .load();
            v12Flyway.migrate();

            Flyway v17Flyway = Flyway.configure()
                    .dataSource(upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword())
                    .locations("classpath:db/migration")
                    .load();
            var result = v17Flyway.migrate();
            assertThat(result.migrationsExecuted).isEqualTo(5);
            assertThat(result.targetSchemaVersion).isEqualTo("17");

            try (Connection conn = DriverManager.getConnection(
                    upgradeDb.getJdbcUrl(), upgradeDb.getUsername(), upgradeDb.getPassword());
                 Statement st = conn.createStatement()) {
                var rs = st.executeQuery("""
                        SELECT
                          COUNT(*) FILTER (WHERE review_status = 'PUBLISHED' AND active = true) AS published_cnt,
                          COUNT(*) FILTER (WHERE review_status = 'DRAFT' AND active = false) AS draft_cnt,
                          COUNT(DISTINCT question_group_id) AS group_cnt
                        FROM questions
                        """);
                rs.next();
                assertThat(rs.getInt("published_cnt")).isEqualTo(160);
                assertThat(rs.getInt("draft_cnt")).isEqualTo(240);
                assertThat(rs.getInt("group_cnt")).isEqualTo(400);

                var subRs = st.executeQuery("""
                        SELECT COUNT(*) FROM (
                          SELECT st.id
                          FROM skill_subtopics st
                          LEFT JOIN questions q ON q.subtopic_id = st.id
                          GROUP BY st.id
                          HAVING COUNT(DISTINCT q.question_group_id) < 3
                        ) s
                        """);
                subRs.next();
                assertThat(subRs.getInt(1)).isEqualTo(0);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
