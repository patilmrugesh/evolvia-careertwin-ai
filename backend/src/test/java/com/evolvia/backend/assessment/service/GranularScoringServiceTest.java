package com.evolvia.backend.assessment.service;

import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.service.GranularScoringService.SkillCoverageContext;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GranularScoringServiceTest {

    private final GranularScoringService service = new GranularScoringService(new AssessmentEvidenceProperties());

    private AssessmentAnswer ans(Skill skill, SkillTopic topic, SkillSubtopic subtopic, Difficulty diff, boolean correct) {
        Question q = Question.builder()
                .id(UUID.randomUUID())
                .questionGroupId(UUID.randomUUID())
                .skill(skill)
                .topic(topic)
                .subtopic(subtopic)
                .difficulty(diff)
                .prompt("Q")
                .options(List.of(new QuestionOption("A", "A"), new QuestionOption("B", "B")))
                .correctOptionId("A")
                .explanation("E")
                .active(true)
                .build();
        return AssessmentAnswer.builder()
                .id(new AssessmentAnswerId(UUID.randomUUID(), q.getId()))
                .question(q)
                .selectedOptionId(correct ? "A" : "B")
                .isCorrect(correct)
                .build();
    }

    @Test
    void topicScopedAttempt_neverProducesMeasuredSkillEvidence() {
        Skill java = Skill.builder().id(UUID.randomUUID()).name("Java").category("Backend").build();
        SkillTopic t1 = SkillTopic.builder().id(UUID.randomUUID()).skill(java).slug("t1").name("T1").description("d").learningObjective("o").difficulty(Difficulty.EASY).displayOrder(1).active(true).createdAt(Instant.now()).build();
        SkillSubtopic s1 = SkillSubtopic.builder().id(UUID.randomUUID()).skill(java).topic(t1).slug("s1").name("S1").description("d").learningObjective("o").difficulty(Difficulty.EASY).displayOrder(1).active(true).createdAt(Instant.now()).build();

        AssessmentAttempt attempt = AssessmentAttempt.builder()
                .id(UUID.randomUUID())
                .scopeType(AssessmentScopeType.TOPIC)
                .targetTopic(t1)
                .build();

        // 5 correct answers in a single topic -> topic is MEASURED (>=3), subtopic is MEASURED (>=2), but skill MUST be INSUFFICIENT_EVIDENCE
        List<AssessmentAnswer> answers = List.of(
                ans(java, t1, s1, Difficulty.EASY, true),
                ans(java, t1, s1, Difficulty.MEDIUM, true),
                ans(java, t1, s1, Difficulty.HARD, true),
                ans(java, t1, s1, Difficulty.MEDIUM, true),
                ans(java, t1, s1, Difficulty.EASY, true)
        );

        var computed = service.compute(attempt, answers, Map.of(java.getId(), new SkillCoverageContext(6, 3)));
        assertThat(computed.skillScores()).hasSize(1);
        assertThat(computed.skillScores().getFirst().getEvidenceStatus()).isEqualTo(EvidenceStatus.INSUFFICIENT_EVIDENCE);

        assertThat(computed.topicScores()).hasSize(1);
        assertThat(computed.topicScores().getFirst().getEvidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
        assertThat(computed.topicScores().getFirst().getScore()).isEqualByComparingTo("100.00");

        assertThat(computed.subtopicScores()).hasSize(1);
        assertThat(computed.subtopicScores().getFirst().getEvidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
    }

    @Test
    void skillScopedAttempt_requiresRepresentativeTopicCoverageAndDifficultyDiversity() {
        Skill java = Skill.builder().id(UUID.randomUUID()).name("Java").category("Backend").build();
        SkillTopic t1 = SkillTopic.builder().id(UUID.randomUUID()).skill(java).slug("t1").name("T1").description("d").learningObjective("o").difficulty(Difficulty.EASY).displayOrder(1).active(true).createdAt(Instant.now()).build();
        SkillTopic t2 = SkillTopic.builder().id(UUID.randomUUID()).skill(java).slug("t2").name("T2").description("d").learningObjective("o").difficulty(Difficulty.MEDIUM).displayOrder(2).active(true).createdAt(Instant.now()).build();
        SkillTopic t3 = SkillTopic.builder().id(UUID.randomUUID()).skill(java).slug("t3").name("T3").description("d").learningObjective("o").difficulty(Difficulty.HARD).displayOrder(3).active(true).createdAt(Instant.now()).build();

        AssessmentAttempt attempt = AssessmentAttempt.builder()
                .id(UUID.randomUUID())
                .scopeType(AssessmentScopeType.SKILL)
                .targetSkill(java)
                .build();

        // 5 questions across only 2 of 6 topics (<50% ratio = 3) -> INSUFFICIENT_EVIDENCE
        List<AssessmentAnswer> twoTopicsOnly = List.of(
                ans(java, t1, null, Difficulty.EASY, true),
                ans(java, t1, null, Difficulty.MEDIUM, true),
                ans(java, t1, null, Difficulty.HARD, true),
                ans(java, t2, null, Difficulty.EASY, true),
                ans(java, t2, null, Difficulty.MEDIUM, false)
        );
        var insufficient = service.compute(attempt, twoTopicsOnly, Map.of(java.getId(), new SkillCoverageContext(6, 3)));
        assertThat(insufficient.skillScores().getFirst().getEvidenceStatus()).isEqualTo(EvidenceStatus.INSUFFICIENT_EVIDENCE);

        // 5 questions across 3 of 6 topics (>=50%) and 2+ difficulties -> MEASURED
        List<AssessmentAnswer> threeTopics = List.of(
                ans(java, t1, null, Difficulty.EASY, false),
                ans(java, t1, null, Difficulty.MEDIUM, false),
                ans(java, t2, null, Difficulty.EASY, false),
                ans(java, t2, null, Difficulty.HARD, false),
                ans(java, t3, null, Difficulty.MEDIUM, false)
        );
        var measuredZero = service.compute(attempt, threeTopics, Map.of(java.getId(), new SkillCoverageContext(6, 3)));
        assertThat(measuredZero.skillScores().getFirst().getEvidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
        assertThat(measuredZero.skillScores().getFirst().getScore()).isEqualByComparingTo("0.00");
    }
}
