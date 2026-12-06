package com.evolvia.backend.assessment.service;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionSelectionEngineTest {

    private final QuestionSelectionEngine engine = new QuestionSelectionEngine();

    private Question buildQ(UUID id, UUID groupId, int version, Skill skill, SkillTopic topic, Difficulty diff) {
        return Question.builder()
                .id(id)
                .questionGroupId(groupId)
                .version(version)
                .skill(skill)
                .topic(topic)
                .difficulty(diff)
                .prompt("Prompt " + id)
                .options(List.of(new QuestionOption("A", "Opt A"), new QuestionOption("B", "Opt B")))
                .correctOptionId("A")
                .explanation("Explanation")
                .active(true)
                .build();
    }

    @Test
    void select_deduplicatesByQuestionGroupAndPrefersUnseenThenOldestExposure() {
        Skill skill = Skill.builder().id(UUID.randomUUID()).name("Java").category("Backend").build();
        SkillTopic topic1 = SkillTopic.builder().id(UUID.fromString("00000000-0000-0000-0000-000000000010")).skill(skill).slug("t1").name("T1").description("d").learningObjective("o").difficulty(Difficulty.EASY).displayOrder(1).active(true).createdAt(Instant.now()).build();
        SkillTopic topic2 = SkillTopic.builder().id(UUID.fromString("00000000-0000-0000-0000-000000000020")).skill(skill).slug("t2").name("T2").description("d").learningObjective("o").difficulty(Difficulty.MEDIUM).displayOrder(2).active(true).createdAt(Instant.now()).build();

        UUID groupSeenRecent = UUID.randomUUID();
        UUID groupSeenOld = UUID.randomUUID();
        UUID groupUnseen1 = UUID.randomUUID();
        UUID groupUnseen2 = UUID.randomUUID();

        Question qRecentV1 = buildQ(UUID.randomUUID(), groupSeenRecent, 1, skill, topic1, Difficulty.EASY);
        Question qRecentV2 = buildQ(UUID.randomUUID(), groupSeenRecent, 2, skill, topic1, Difficulty.EASY); // same group!
        Question qOld = buildQ(UUID.randomUUID(), groupSeenOld, 1, skill, topic1, Difficulty.MEDIUM);
        Question qUnseen1 = buildQ(UUID.randomUUID(), groupUnseen1, 1, skill, topic1, Difficulty.HARD);
        Question qUnseen2 = buildQ(UUID.randomUUID(), groupUnseen2, 1, skill, topic2, Difficulty.MEDIUM);

        Map<UUID, Instant> exposure = Map.of(
                groupSeenRecent, Instant.parse("2026-12-01T12:00:00Z"),
                groupSeenOld, Instant.parse("2026-11-01T12:00:00Z")
        );

        var result = engine.select(List.of(qRecentV1, qRecentV2, qOld, qUnseen1, qUnseen2), exposure, 3);

        assertThat(result.availableCount()).isEqualTo(4);
        assertThat(result.selectedQuestions()).hasSize(3);
        Set<UUID> selectedGroups = result.selectedQuestions().stream()
                .map(Question::getQuestionGroupId)
                .collect(Collectors.toSet());
        assertThat(selectedGroups).containsExactlyInAnyOrder(groupUnseen1, groupUnseen2, groupSeenOld);
    }

    @Test
    void select_returnsHonestCoverageNoticeWhenPoolSmallerThanRequested() {
        Skill skill = Skill.builder().id(UUID.randomUUID()).name("SQL").category("Data").build();
        Question q1 = buildQ(UUID.randomUUID(), UUID.randomUUID(), 1, skill, null, Difficulty.EASY);
        Question q2 = buildQ(UUID.randomUUID(), UUID.randomUUID(), 1, skill, null, Difficulty.MEDIUM);

        var result = engine.select(List.of(q1, q2), Map.of(), 10);

        assertThat(result.selectedQuestions()).hasSize(2);
        assertThat(result.availableCount()).isEqualTo(2);
        assertThat(result.coverageNotice()).contains("Only 2 published question(s)");
    }
}
