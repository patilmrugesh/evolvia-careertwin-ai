package com.evolvia.backend.assessment.service;

import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.StudentSkillScore;
import com.evolvia.backend.assessment.entity.StudentSkillScoreId;
import com.evolvia.backend.assessment.entity.StudentSubtopicScore;
import com.evolvia.backend.assessment.entity.StudentSubtopicScoreId;
import com.evolvia.backend.assessment.entity.StudentTopicScore;
import com.evolvia.backend.assessment.entity.StudentTopicScoreId;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Computes skill, topic, and subtopic scores with explicit evidence-sufficiency classification
 * ({@link EvidenceStatus#MEASURED} vs {@link EvidenceStatus#INSUFFICIENT_EVIDENCE}).
 */
@Service
@RequiredArgsConstructor
public class GranularScoringService {

    private final AssessmentEvidenceProperties evidenceProperties;

    public record SkillCoverageContext(
            int totalActiveTopics,
            int availableDistinctDifficulties,
            int totalPublishedQuestions
    ) {
        public SkillCoverageContext(int totalActiveTopics, int availableDistinctDifficulties) {
            this(totalActiveTopics, availableDistinctDifficulties, Integer.MAX_VALUE);
        }
    }

    public record ComputedScores(
            List<StudentSkillScore> skillScores,
            List<StudentTopicScore> topicScores,
            List<StudentSubtopicScore> subtopicScores
    ) {
    }

    public ComputedScores compute(
            AssessmentAttempt attempt,
            List<AssessmentAnswer> answers,
            Map<UUID, SkillCoverageContext> skillContextById) {
        Map<UUID, List<AssessmentAnswer>> bySkill = new LinkedHashMap<>();
        Map<UUID, List<AssessmentAnswer>> byTopic = new LinkedHashMap<>();
        Map<UUID, List<AssessmentAnswer>> bySubtopic = new LinkedHashMap<>();

        for (AssessmentAnswer answer : answers) {
            bySkill.computeIfAbsent(answer.getQuestion().getSkill().getId(), k -> new ArrayList<>()).add(answer);
            if (answer.getQuestion().getTopic() != null) {
                byTopic.computeIfAbsent(answer.getQuestion().getTopic().getId(), k -> new ArrayList<>()).add(answer);
            }
            if (answer.getQuestion().getSubtopic() != null) {
                bySubtopic.computeIfAbsent(answer.getQuestion().getSubtopic().getId(), k -> new ArrayList<>()).add(answer);
            }
        }

        List<StudentSkillScore> skillScores = bySkill.values().stream()
                .map(skillAnswers -> {
                    Skill skill = skillAnswers.getFirst().getQuestion().getSkill();
                    int total = skillAnswers.size();
                    int correct = countCorrect(skillAnswers);
                    EvidenceStatus status = classifySkillEvidence(
                            attempt.getScopeType(),
                            skillAnswers,
                            skillContextById.getOrDefault(skill.getId(), new SkillCoverageContext(1, 1))
                    );
                    return StudentSkillScore.builder()
                            .id(new StudentSkillScoreId(attempt.getId(), skill.getId()))
                            .attempt(attempt)
                            .skill(skill)
                            .score(percentage(correct, total))
                            .questionCount(total)
                            .correctCount(correct)
                            .evidenceStatus(status)
                            .build();
                })
                .sorted(Comparator.comparing(s -> s.getSkill().getName()))
                .toList();

        List<StudentTopicScore> topicScores = byTopic.values().stream()
                .map(topicAnswers -> {
                    SkillTopic topic = topicAnswers.getFirst().getQuestion().getTopic();
                    int total = topicAnswers.size();
                    int correct = countCorrect(topicAnswers);
                    EvidenceStatus status = total >= evidenceProperties.getTopicMinQuestions()
                            ? EvidenceStatus.MEASURED
                            : EvidenceStatus.INSUFFICIENT_EVIDENCE;
                    return StudentTopicScore.builder()
                            .id(new StudentTopicScoreId(attempt.getId(), topic.getId()))
                            .attempt(attempt)
                            .topic(topic)
                            .skill(topic.getSkill())
                            .score(percentage(correct, total))
                            .questionCount(total)
                            .correctCount(correct)
                            .evidenceStatus(status)
                            .build();
                })
                .sorted(Comparator.comparing(t -> t.getTopic().getDisplayOrder()))
                .toList();

        List<StudentSubtopicScore> subtopicScores = bySubtopic.values().stream()
                .map(subtopicAnswers -> {
                    SkillSubtopic subtopic = subtopicAnswers.getFirst().getQuestion().getSubtopic();
                    int total = subtopicAnswers.size();
                    int correct = countCorrect(subtopicAnswers);
                    EvidenceStatus status = total >= evidenceProperties.getSubtopicMinQuestions()
                            ? EvidenceStatus.MEASURED
                            : EvidenceStatus.INSUFFICIENT_EVIDENCE;
                    return StudentSubtopicScore.builder()
                            .id(new StudentSubtopicScoreId(attempt.getId(), subtopic.getId()))
                            .attempt(attempt)
                            .subtopic(subtopic)
                            .topic(subtopic.getTopic())
                            .skill(subtopic.getSkill())
                            .score(percentage(correct, total))
                            .questionCount(total)
                            .correctCount(correct)
                            .evidenceStatus(status)
                            .build();
                })
                .sorted(Comparator.comparing(st -> st.getSubtopic().getDisplayOrder()))
                .toList();

        return new ComputedScores(skillScores, topicScores, subtopicScores);
    }

    public EvidenceStatus classifySkillEvidence(
            AssessmentScopeType scopeType,
            List<AssessmentAnswer> skillAnswers,
            SkillCoverageContext context) {
        if (scopeType == AssessmentScopeType.TOPIC
                || scopeType == AssessmentScopeType.SUBTOPIC
                || scopeType == AssessmentScopeType.TARGETED_REASSESSMENT) {
            return EvidenceStatus.INSUFFICIENT_EVIDENCE;
        }
        int total = skillAnswers.size();
        int effectiveMinQuestions = (scopeType == AssessmentScopeType.COMPREHENSIVE || scopeType == AssessmentScopeType.ROLE)
                ? Math.min(Math.max(1, context.totalPublishedQuestions()), evidenceProperties.getSkillMinQuestions())
                : evidenceProperties.getSkillMinQuestions();
        if (total < effectiveMinQuestions) {
            return EvidenceStatus.INSUFFICIENT_EVIDENCE;
        }

        Set<UUID> coveredTopics = new HashSet<>();
        Set<Difficulty> coveredDifficulties = new HashSet<>();
        for (AssessmentAnswer a : skillAnswers) {
            if (a.getQuestion().getTopic() != null) {
                coveredTopics.add(a.getQuestion().getTopic().getId());
            }
            coveredDifficulties.add(a.getQuestion().getDifficulty());
        }

        int minTopicsRequired = 0;
        if (context.totalActiveTopics() > 0) {
            int totalTopics = context.totalActiveTopics();
            minTopicsRequired = (int) Math.ceil(totalTopics * evidenceProperties.getSkillMinTopicCoverageRatio());
            if (totalTopics >= 2) {
                minTopicsRequired = Math.max(2, minTopicsRequired);
            }
            minTopicsRequired = Math.min(totalTopics, minTopicsRequired);
        }

        int minDifficultiesRequired = Math.min(
                Math.max(1, context.availableDistinctDifficulties()),
                evidenceProperties.getSkillMinDistinctDifficulties());

        if (coveredTopics.size() < minTopicsRequired || coveredDifficulties.size() < minDifficultiesRequired) {
            return EvidenceStatus.INSUFFICIENT_EVIDENCE;
        }

        return EvidenceStatus.MEASURED;
    }

    private int countCorrect(List<AssessmentAnswer> answers) {
        return (int) answers.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
    }

    public BigDecimal percentage(int correct, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(correct)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }
}
