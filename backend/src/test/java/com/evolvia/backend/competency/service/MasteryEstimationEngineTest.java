package com.evolvia.backend.competency.service;

import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.competency.entity.CompetencyExplanationCode;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;
import com.evolvia.backend.competency.service.MasteryEstimationEngine.AnswerObservation;
import com.evolvia.backend.competency.service.MasteryEstimationEngine.ConceptEstimate;
import com.evolvia.backend.competency.service.MasteryEstimationEngine.ConceptKey;
import com.evolvia.backend.competency.service.MasteryEstimationEngine.SkillMetadata;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MasteryEstimationEngineTest {

    private final MasteryEstimationEngine engine = new MasteryEstimationEngine();
    private final AssessmentEvidenceProperties thresholds = new AssessmentEvidenceProperties();

    private final UUID skillId = UUID.randomUUID();
    private final UUID topic1 = UUID.randomUUID();
    private final UUID topic2 = UUID.randomUUID();
    private final UUID sub1 = UUID.randomUUID();
    private final UUID sub2 = UUID.randomUUID();

    @Test
    void emptyHistory_returnsEmptyMap() {
        Map<ConceptKey, ConceptEstimate> res = engine.computeAll(List.of(), Map.of(), thresholds);
        assertThat(res).isEmpty();
    }

    @Test
    void singleQuestionCorrect_remainsInsufficientEvidence() {
        List<AnswerObservation> obs = List.of(
                new AnswerObservation(UUID.randomUUID(), Instant.now(), UUID.randomUUID(), UUID.randomUUID(),
                        Difficulty.MEDIUM, skillId, topic1, sub1, true)
        );
        ConceptEstimate skillEst = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 3)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        assertThat(skillEst.proficiencyScore()).isEqualByComparingTo("100.00");
        assertThat(skillEst.evidenceStatus()).isEqualTo(EvidenceStatus.INSUFFICIENT_EVIDENCE);
        assertThat(skillEst.proficiencyBand()).isEqualTo(ProficiencyBand.UNVERIFIED);
        assertThat(skillEst.trend()).isEqualTo(CompetencyTrend.INSUFFICIENT_HISTORY);
    }

    @Test
    void repeatedSameQuestionTenTimes_saturatesAndNeverReachesMeasured() {
        UUID groupId = UUID.randomUUID();
        List<AnswerObservation> obs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            obs.add(new AnswerObservation(
                    UUID.randomUUID(),
                    Instant.parse("2026-12-01T00:00:00Z").plusSeconds(i * 60L),
                    UUID.randomUUID(),
                    groupId,
                    Difficulty.MEDIUM,
                    skillId,
                    topic1,
                    sub1,
                    true
            ));
        }

        Map<ConceptKey, ConceptEstimate> res = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 3)), thresholds);
        ConceptEstimate skillEst = res.get(new ConceptKey(ConceptGranularity.SKILL, skillId));
        ConceptEstimate subEst = res.get(new ConceptKey(ConceptGranularity.SUBTOPIC, sub1));

        assertThat(skillEst.distinctQuestionGroups()).isEqualTo(1);
        assertThat(skillEst.effectiveQuestionCount()).isEqualByComparingTo("1.50");
        assertThat(skillEst.contributingAttempts()).isEqualTo(3);
        assertThat(skillEst.evidenceStatus()).isEqualTo(EvidenceStatus.INSUFFICIENT_EVIDENCE);
        assertThat(skillEst.explanationCode()).isEqualTo(CompetencyExplanationCode.EVIDENCE_SATURATED_REPEATED_QUESTIONS);
        assertThat(subEst.evidenceStatus()).isEqualTo(EvidenceStatus.INSUFFICIENT_EVIDENCE);
    }

    @Test
    void improvingAndDecliningSequences_detectCorrectTrendAndRecencyWeighting() {
        // Improving: 20% -> 40% -> 80% -> 100% across 4 distinct unseen attempts (5 Qs each)
        List<AnswerObservation> improving = new ArrayList<>();
        int[] correctPerAttempt = {1, 2, 4, 5};
        for (int a = 0; a < 4; a++) {
            UUID attemptId = UUID.randomUUID();
            Instant t = Instant.parse("2026-12-01T00:00:00Z").plusSeconds(a * 3600L);
            for (int q = 0; q < 5; q++) {
                improving.add(new AnswerObservation(
                        attemptId, t, UUID.randomUUID(), UUID.randomUUID(),
                        q % 2 == 0 ? Difficulty.EASY : Difficulty.HARD,
                        skillId, q < 3 ? topic1 : topic2, q < 3 ? sub1 : sub2,
                        q < correctPerAttempt[a]
                ));
            }
        }
        ConceptEstimate imp = engine.computeAll(improving, Map.of(skillId, new SkillMetadata(4, 2)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));
        assertThat(imp.evidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
        assertThat(imp.trend()).isEqualTo(CompetencyTrend.IMPROVING);
        assertThat(imp.proficiencyScore()).isGreaterThan(BigDecimal.valueOf(60.0));

        // Declining: 100% -> 80% -> 20% -> 0%
        List<AnswerObservation> declining = new ArrayList<>();
        int[] declineCorrect = {5, 4, 1, 0};
        for (int a = 0; a < 4; a++) {
            UUID attemptId = UUID.randomUUID();
            Instant t = Instant.parse("2026-12-01T00:00:00Z").plusSeconds(a * 3600L);
            for (int q = 0; q < 5; q++) {
                declining.add(new AnswerObservation(
                        attemptId, t, UUID.randomUUID(), UUID.randomUUID(),
                        q % 2 == 0 ? Difficulty.EASY : Difficulty.HARD,
                        skillId, q < 3 ? topic1 : topic2, q < 3 ? sub1 : sub2,
                        q < declineCorrect[a]
                ));
            }
        }
        ConceptEstimate dec = engine.computeAll(declining, Map.of(skillId, new SkillMetadata(4, 2)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));
        assertThat(dec.trend()).isEqualTo(CompetencyTrend.DECLINING);
        assertThat(dec.proficiencyScore()).isLessThan(BigDecimal.valueOf(50.0));
    }

    @Test
    void zeroScoreWithSufficientBreadth_isMeasuredFoundationalNotUnknown() {
        UUID attemptId = UUID.randomUUID();
        Instant t = Instant.now();
        List<AnswerObservation> obs = List.of(
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.EASY, skillId, topic1, sub1, false),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.MEDIUM, skillId, topic1, sub1, false),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.MEDIUM, skillId, topic1, sub1, false),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic2, sub2, false),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic2, sub2, false)
        );

        ConceptEstimate est = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 3)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        assertThat(est.proficiencyScore()).isEqualByComparingTo("0.00");
        assertThat(est.evidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
        assertThat(est.proficiencyBand()).isEqualTo(ProficiencyBand.FOUNDATIONAL);
        assertThat(est.explanationCode()).isEqualTo(CompetencyExplanationCode.MEASURED_ZERO_PROFICIENCY);
    }

    @Test
    void difficultyWeighting_penalizesHardMissesMoreThanEasySuccesses() {
        UUID attemptId = UUID.randomUUID();
        Instant t = Instant.now();
        // 3 EASY right (2.40), 2 HARD wrong (2.50 wrong) -> 2.40 / 4.90 = 48.98%
        List<AnswerObservation> obs = List.of(
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.EASY, skillId, topic1, sub1, true),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.EASY, skillId, topic1, sub1, true),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.EASY, skillId, topic1, sub1, true),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic2, sub2, false),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic2, sub2, false)
        );

        ConceptEstimate est = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 3)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        assertThat(est.proficiencyScore()).isEqualByComparingTo("48.98");
        assertThat(est.evidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
    }

    @Test
    void fourHardQuestions_cannotBypassMinFiveDistinctGroupsForSkill() {
        UUID attemptId = UUID.randomUUID();
        Instant t = Instant.now();
        List<AnswerObservation> obs = List.of(
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic1, sub1, true),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic1, sub1, true),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic2, sub2, true),
                new AnswerObservation(attemptId, t, UUID.randomUUID(), UUID.randomUUID(), Difficulty.HARD, skillId, topic2, sub2, true)
        );
        ConceptEstimate est = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 3)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        assertThat(est.distinctQuestionGroups()).isEqualTo(4);
        assertThat(est.effectiveQuestionCount()).isEqualByComparingTo("4.00");
        assertThat(est.evidenceStatus()).isEqualTo(EvidenceStatus.INSUFFICIENT_EVIDENCE);
    }

    @Test
    void abandonedStartedAttempt_incrementsExposureWithoutContributingGradedFailure() {
        UUID groupId = UUID.randomUUID();
        UUID abandonedAttempt = UUID.randomUUID();
        UUID submittedAttempt = UUID.randomUUID();
        Instant t1 = Instant.parse("2026-12-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-01T10:05:00Z");

        List<AnswerObservation> obs = List.of(
                new AnswerObservation(abandonedAttempt, AttemptStatus.STARTED, t1, null,
                        UUID.randomUUID(), groupId, Difficulty.MEDIUM, skillId, topic1, sub1, false),
                new AnswerObservation(submittedAttempt, AttemptStatus.SUBMITTED, t2, t2,
                        UUID.randomUUID(), groupId, Difficulty.MEDIUM, skillId, topic1, sub1, true)
        );
        ConceptEstimate est = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 3)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        // Abandoned attempt was NOT graded, yet second encounter got w_exp(2) = 0.35
        assertThat(est.totalAnswers()).isEqualTo(1);
        assertThat(est.correctCount()).isEqualTo(1);
        assertThat(est.effectiveQuestionCount()).isEqualByComparingTo("0.35");
        assertThat(est.proficiencyScore()).isEqualByComparingTo("100.00");
    }

    @Test
    void equalWeightProgression_30_50_70_90_computesExact6403() {
        // 4 comparable attempts of 10 MEDIUM questions each: 3/10, 5/10, 7/10, 9/10
        List<AnswerObservation> obs = new ArrayList<>();
        int[] scores = {3, 5, 7, 9};
        for (int a = 0; a < 4; a++) {
            UUID attemptId = UUID.randomUUID();
            Instant t = Instant.parse("2026-12-01T00:00:00Z").plusSeconds(a * 3600L);
            for (int q = 0; q < 10; q++) {
                obs.add(new AnswerObservation(
                        attemptId, t, UUID.randomUUID(), UUID.randomUUID(),
                        Difficulty.MEDIUM, skillId, q < 5 ? topic1 : topic2, q < 5 ? sub1 : sub2,
                        q < scores[a]
                ));
            }
        }
        ConceptEstimate est = engine.computeAll(obs, Map.of(skillId, new SkillMetadata(4, 1)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        assertThat(est.proficiencyScore()).isEqualByComparingTo("64.03");
        assertThat(est.trend()).isEqualTo(CompetencyTrend.IMPROVING);
        assertThat(est.evidenceStatus()).isEqualTo(EvidenceStatus.MEASURED);
        assertThat(est.proficiencyBand()).isEqualTo(ProficiencyBand.DEVELOPING);
    }

    @Test
    void identicalLatestScoreWithDifferentHistories_producesDistinctProficiencyAndTrends() {
        // Student 1: 40% -> 80% (5 MEDIUM each)
        List<AnswerObservation> s1 = new ArrayList<>();
        for (int a = 0; a < 2; a++) {
            UUID aid = UUID.randomUUID();
            Instant t = Instant.parse("2026-12-01T00:00:00Z").plusSeconds(a * 3600L);
            int right = a == 0 ? 2 : 4;
            for (int q = 0; q < 5; q++) {
                s1.add(new AnswerObservation(aid, t, UUID.randomUUID(), UUID.randomUUID(),
                        Difficulty.MEDIUM, skillId, q < 3 ? topic1 : topic2, sub1, q < right));
            }
        }
        // Student 2: 80% -> 80%
        List<AnswerObservation> s2 = new ArrayList<>();
        for (int a = 0; a < 2; a++) {
            UUID aid = UUID.randomUUID();
            Instant t = Instant.parse("2026-12-01T00:00:00Z").plusSeconds(a * 3600L);
            for (int q = 0; q < 5; q++) {
                s2.add(new AnswerObservation(aid, t, UUID.randomUUID(), UUID.randomUUID(),
                        Difficulty.MEDIUM, skillId, q < 3 ? topic1 : topic2, sub1, q < 4));
            }
        }
        ConceptEstimate e1 = engine.computeAll(s1, Map.of(skillId, new SkillMetadata(4, 1)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));
        ConceptEstimate e2 = engine.computeAll(s2, Map.of(skillId, new SkillMetadata(4, 1)), thresholds)
                .get(new ConceptKey(ConceptGranularity.SKILL, skillId));

        assertThat(e1.proficiencyScore()).isEqualByComparingTo("61.62");
        assertThat(e1.trend()).isEqualTo(CompetencyTrend.IMPROVING);
        assertThat(e2.proficiencyScore()).isEqualByComparingTo("80.00");
        assertThat(e2.trend()).isEqualTo(CompetencyTrend.STABLE);
    }

    @Test
    void singlePassCheckpoints_matchesOracleComputeAllAcrossOutOfOrderAttempts() {
        UUID g1 = UUID.randomUUID();
        UUID g2 = UUID.randomUUID();
        UUID g3 = UUID.randomUUID();
        UUID g4 = UUID.randomUUID();
        UUID a1 = UUID.randomUUID();
        UUID a2 = UUID.randomUUID();
        UUID a3Started = UUID.randomUUID();
        Instant t0 = Instant.parse("2026-12-01T00:00:00Z");

        // a2 started BEFORE a1, but submitted AFTER a1; a3Started is unsubmitted
        List<AnswerObservation> obs = List.of(
                new AnswerObservation(a1, AttemptStatus.SUBMITTED, t0.plusSeconds(120), t0.plusSeconds(200),
                        UUID.randomUUID(), g1, Difficulty.EASY, skillId, topic1, sub1, true),
                new AnswerObservation(a1, AttemptStatus.SUBMITTED, t0.plusSeconds(120), t0.plusSeconds(200),
                        UUID.randomUUID(), g2, Difficulty.MEDIUM, skillId, topic2, sub2, false),
                new AnswerObservation(a2, AttemptStatus.SUBMITTED, t0.plusSeconds(60), t0.plusSeconds(300),
                        UUID.randomUUID(), g1, Difficulty.EASY, skillId, topic1, sub1, false),
                new AnswerObservation(a2, AttemptStatus.SUBMITTED, t0.plusSeconds(60), t0.plusSeconds(300),
                        UUID.randomUUID(), g3, Difficulty.HARD, skillId, topic1, sub1, true),
                new AnswerObservation(a2, AttemptStatus.SUBMITTED, t0.plusSeconds(60), t0.plusSeconds(300),
                        UUID.randomUUID(), g4, Difficulty.MEDIUM, skillId, topic2, sub2, true),
                new AnswerObservation(a3Started, AttemptStatus.STARTED, t0.plusSeconds(90), null,
                        UUID.randomUUID(), g3, Difficulty.HARD, skillId, topic1, sub1, false)
        );

        Map<UUID, SkillMetadata> meta = Map.of(skillId, new SkillMetadata(4, 3));
        Map<ConceptKey, ConceptEstimate> oracleFinal = engine.computeAll(obs, meta, thresholds);
        List<MasteryEstimationEngine.AttemptCheckpoint> checkpoints =
                engine.computeAllWithCheckpoints(obs, meta, thresholds);

        assertThat(checkpoints).hasSize(2);
        assertThat(checkpoints.get(0).attemptId()).isEqualTo(a1);
        assertThat(checkpoints.get(1).attemptId()).isEqualTo(a2);

        ConceptEstimate oracleSkill = oracleFinal.get(new ConceptKey(ConceptGranularity.SKILL, skillId));
        ConceptEstimate fastSkill = checkpoints.get(1).touchedEstimates().get(new ConceptKey(ConceptGranularity.SKILL, skillId));
        assertThat(fastSkill.proficiencyScore()).isEqualByComparingTo(oracleSkill.proficiencyScore());
        assertThat(fastSkill.effectiveQuestionCount()).isEqualByComparingTo(oracleSkill.effectiveQuestionCount());
        assertThat(fastSkill.distinctQuestionGroups()).isEqualTo(oracleSkill.distinctQuestionGroups());
        assertThat(fastSkill.evidenceStatus()).isEqualTo(oracleSkill.evidenceStatus());
        assertThat(fastSkill.trend()).isEqualTo(oracleSkill.trend());
        assertThat(fastSkill.consistencyScore()).isEqualTo(oracleSkill.consistencyScore());
    }
}
