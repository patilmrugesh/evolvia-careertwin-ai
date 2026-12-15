package com.evolvia.backend.competency.service;

import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.competency.entity.CompetencyExplanationCode;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pure, deterministic longitudinal mastery estimation engine ({@code EVOLVIA_LONGITUDINAL_V1}).
 *
 * <p>Guarantees:
 * <ul>
 *   <li>Conservative exposure tracking uses ALL assigned attempts (STARTED + SUBMITTED)
 *       ordered by assignment chronology {@code (startedAt ASC, attemptId ASC, questionId ASC)}.</li>
 *   <li>Graded proficiency and independent evidence use SUBMITTED attempts only, ordered
 *       by {@code (submittedAt ASC, attemptId ASC)}.</li>
 *   <li>Difficulty weights affect proficiency numerator/denominator ONLY, never
 *       {@code distinctQuestionGroups} or {@code effectiveQuestionCount}.</li>
 * </ul>
 */
@Component
public class MasteryEstimationEngine {

    public static final String ALGORITHM_VERSION = "EVOLVIA_LONGITUDINAL_V1";
    private static final double RECENCY_DECAY = 0.85;
    private static final double TREND_THRESHOLD_POINTS = 8.0;

    private record AttemptAggregate(double weight, double scoreSum, double accuracyPct, int distinctGroups) {
    }

    public record AnswerObservation(
            UUID attemptId,
            AttemptStatus attemptStatus,
            Instant startedAt,
            Instant submittedAt,
            UUID questionId,
            UUID questionGroupId,
            Difficulty difficulty,
            UUID skillId,
            UUID topicId,
            UUID subtopicId,
            boolean correct
    ) {
        public AnswerObservation(
                UUID attemptId,
                Instant submittedAt,
                UUID questionId,
                UUID questionGroupId,
                Difficulty difficulty,
                UUID skillId,
                UUID topicId,
                UUID subtopicId,
                boolean correct) {
            this(attemptId, AttemptStatus.SUBMITTED, submittedAt, submittedAt, questionId, questionGroupId,
                    difficulty, skillId, topicId, subtopicId, correct);
        }
    }

    public record ConceptKey(ConceptGranularity granularity, UUID conceptId) {
    }

    public record SkillMetadata(int totalActiveTopics, int availableDistinctDifficulties) {
    }

    public record ConceptEstimate(
            ConceptKey key,
            BigDecimal proficiencyScore,
            EvidenceStatus evidenceStatus,
            ProficiencyBand proficiencyBand,
            CompetencyTrend trend,
            BigDecimal consistencyScore,
            int distinctQuestionGroups,
            BigDecimal effectiveQuestionCount,
            int correctCount,
            int totalAnswers,
            int contributingAttempts,
            int easyCount,
            int mediumCount,
            int hardCount,
            int coveredTopics,
            int totalTopics,
            Instant firstAssessedAt,
            Instant lastAssessedAt,
            CompetencyExplanationCode explanationCode,
            Map<String, Object> explanationParams
    ) {
    }

    public record AttemptCheckpoint(
            UUID attemptId,
            Instant submittedAt,
            Map<ConceptKey, ConceptEstimate> touchedEstimates
    ) {
    }

    private record WeightedObservation(AnswerObservation obs, double diffWeight, double expWeight) {
        double effectiveWeight() {
            return diffWeight * expWeight;
        }
    }

    private static final class ConceptAccumulator {
        final ConceptKey key;
        final Set<UUID> distinctGroups = new HashSet<>();
        final Set<UUID> coveredTopics = new HashSet<>();
        final EnumSet<Difficulty> distinctDifficulties = EnumSet.noneOf(Difficulty.class);
        final List<AttemptAggregate> contributing = new ArrayList<>();
        final List<AttemptAggregate> comparable = new ArrayList<>();
        int correctCount = 0;
        int totalAnswers = 0;
        int easyCount = 0;
        int mediumCount = 0;
        int hardCount = 0;
        int saturatedAnswers = 0;
        double totalEffectiveCount = 0.0;
        double recencyNum = 0.0;
        double recencyDen = 0.0;
        Instant firstAt = null;
        Instant lastAt = null;

        ConceptAccumulator(ConceptKey key) {
            this.key = key;
        }

        void addAttempt(List<WeightedObservation> attemptObs, int minGroupsPerAttempt, double minWeightPerAttempt) {
            double wSum = 0.0;
            double sSum = 0.0;
            Set<UUID> attemptGroups = new HashSet<>();
            for (WeightedObservation wo : attemptObs) {
                AnswerObservation obs = wo.obs();
                UUID groupId = obs.questionGroupId() != null ? obs.questionGroupId() : obs.questionId();
                distinctGroups.add(groupId);
                if (obs.topicId() != null) {
                    coveredTopics.add(obs.topicId());
                }
                distinctDifficulties.add(obs.difficulty());
                totalAnswers++;
                if (obs.correct()) {
                    correctCount++;
                }
                switch (obs.difficulty()) {
                    case EASY -> easyCount++;
                    case MEDIUM -> mediumCount++;
                    case HARD -> hardCount++;
                }
                if (wo.expWeight() == 0.0) {
                    saturatedAnswers++;
                }
                totalEffectiveCount += wo.expWeight();
                if (firstAt == null || obs.submittedAt().isBefore(firstAt)) {
                    firstAt = obs.submittedAt();
                }
                if (lastAt == null || obs.submittedAt().isAfter(lastAt)) {
                    lastAt = obs.submittedAt();
                }

                double w = wo.effectiveWeight();
                wSum += w;
                if (obs.correct()) {
                    sSum += w;
                }
                if (wo.expWeight() > 0.0) {
                    attemptGroups.add(groupId);
                }
            }
            if (wSum > 0.0) {
                AttemptAggregate agg = new AttemptAggregate(wSum, sSum, (sSum / wSum) * 100.0, attemptGroups.size());
                contributing.add(agg);
                recencyNum = recencyNum * RECENCY_DECAY + sSum;
                recencyDen = recencyDen * RECENCY_DECAY + wSum;
                if (agg.distinctGroups() >= minGroupsPerAttempt && agg.weight() >= minWeightPerAttempt) {
                    comparable.add(agg);
                }
            }
        }
    }

    public List<AttemptCheckpoint> computeAllWithCheckpoints(
            List<AnswerObservation> assignedChronologicalAnswers,
            Map<UUID, SkillMetadata> skillMetadataById,
            AssessmentEvidenceProperties thresholds) {
        if (assignedChronologicalAnswers.isEmpty()) {
            return List.of();
        }

        List<AnswerObservation> exposureOrdered = assignedChronologicalAnswers.stream()
                .sorted(Comparator.comparing(AnswerObservation::startedAt)
                        .thenComparing(AnswerObservation::attemptId)
                        .thenComparing(AnswerObservation::questionId))
                .toList();

        Map<UUID, Integer> groupEncounters = new HashMap<>();
        List<WeightedObservation> submittedWeighted = new ArrayList<>();
        for (AnswerObservation obs : exposureOrdered) {
            UUID groupId = obs.questionGroupId() != null ? obs.questionGroupId() : obs.questionId();
            int encounter = groupEncounters.merge(groupId, 1, Integer::sum);
            if (obs.attemptStatus() == AttemptStatus.SUBMITTED) {
                submittedWeighted.add(new WeightedObservation(
                        obs,
                        difficultyWeight(obs.difficulty()),
                        exposureWeight(encounter)
                ));
            }
        }

        if (submittedWeighted.isEmpty()) {
            return List.of();
        }

        List<WeightedObservation> gradedChronological = submittedWeighted.stream()
                .sorted(Comparator.comparing((WeightedObservation w) -> w.obs().submittedAt())
                        .thenComparing(w -> w.obs().attemptId())
                        .thenComparing(w -> w.obs().questionId()))
                .toList();

        Map<UUID, List<WeightedObservation>> byAttempt = new LinkedHashMap<>();
        Map<UUID, Instant> submittedAtByAttempt = new HashMap<>();
        for (WeightedObservation wo : gradedChronological) {
            UUID aid = wo.obs().attemptId();
            byAttempt.computeIfAbsent(aid, ignored -> new ArrayList<>()).add(wo);
            submittedAtByAttempt.putIfAbsent(aid, wo.obs().submittedAt());
        }

        Map<ConceptKey, ConceptAccumulator> accumulators = new HashMap<>();
        List<AttemptCheckpoint> checkpoints = new ArrayList<>(byAttempt.size());

        for (Map.Entry<UUID, List<WeightedObservation>> attemptEntry : byAttempt.entrySet()) {
            UUID attemptId = attemptEntry.getKey();
            Instant submittedAt = submittedAtByAttempt.get(attemptId);

            Map<ConceptKey, List<WeightedObservation>> touchedByConcept = new LinkedHashMap<>();
            for (WeightedObservation wo : attemptEntry.getValue()) {
                AnswerObservation obs = wo.obs();
                touchedByConcept.computeIfAbsent(new ConceptKey(ConceptGranularity.SKILL, obs.skillId()), k -> new ArrayList<>()).add(wo);
                if (obs.topicId() != null) {
                    touchedByConcept.computeIfAbsent(new ConceptKey(ConceptGranularity.TOPIC, obs.topicId()), k -> new ArrayList<>()).add(wo);
                }
                if (obs.subtopicId() != null) {
                    touchedByConcept.computeIfAbsent(new ConceptKey(ConceptGranularity.SUBTOPIC, obs.subtopicId()), k -> new ArrayList<>()).add(wo);
                }
            }

            Map<ConceptKey, ConceptEstimate> touchedEstimates = new LinkedHashMap<>(touchedByConcept.size());
            for (Map.Entry<ConceptKey, List<WeightedObservation>> cEntry : touchedByConcept.entrySet()) {
                ConceptKey key = cEntry.getKey();
                ConceptAccumulator acc = accumulators.computeIfAbsent(key, ConceptAccumulator::new);
                acc.addAttempt(cEntry.getValue(), minGroupsPerAttempt(key.granularity()), minWeightPerAttempt(key.granularity()));

                BigDecimal proficiency = acc.recencyDen > 0.0
                        ? BigDecimal.valueOf((acc.recencyNum / acc.recencyDen) * 100.0).setScale(2, RoundingMode.HALF_UP)
                        : null;
                BigDecimal consistency = computeSampleConsistency(acc.comparable);
                CompetencyTrend trend = computeTrend(key.granularity(), acc.comparable, acc.distinctGroups.size());
                SkillMetadata skillMeta = key.granularity() == ConceptGranularity.SKILL
                        ? skillMetadataById.getOrDefault(key.conceptId(), new SkillMetadata(1, 1))
                        : new SkillMetadata(1, 1);
                EvidenceStatus status = classifyEvidence(
                        key.granularity(),
                        acc.distinctGroups.size(),
                        acc.totalEffectiveCount,
                        acc.distinctDifficulties.size(),
                        acc.coveredTopics.size(),
                        skillMeta,
                        thresholds
                );
                ProficiencyBand band = classifyBand(status, proficiency);
                CompetencyExplanationCode code = selectExplanationCode(
                        acc.contributing.size(), status, proficiency, trend, acc.saturatedAnswers,
                        key.granularity(), acc.coveredTopics.size(), skillMeta.totalActiveTopics()
                );

                Map<String, Object> params = new LinkedHashMap<>();
                params.put("distinctQuestionGroups", acc.distinctGroups.size());
                params.put("effectiveQuestionCount", BigDecimal.valueOf(acc.totalEffectiveCount).setScale(2, RoundingMode.HALF_UP));
                params.put("contributingAttempts", acc.contributing.size());
                params.put("coveredTopics", acc.coveredTopics.size());
                params.put("totalTopics", key.granularity() == ConceptGranularity.SKILL ? skillMeta.totalActiveTopics() : 1);
                params.put("saturatedAnswers", acc.saturatedAnswers);

                touchedEstimates.put(key, new ConceptEstimate(
                        key,
                        proficiency,
                        status,
                        band,
                        trend,
                        consistency,
                        acc.distinctGroups.size(),
                        BigDecimal.valueOf(acc.totalEffectiveCount).setScale(2, RoundingMode.HALF_UP),
                        acc.correctCount,
                        acc.totalAnswers,
                        acc.contributing.size(),
                        acc.easyCount,
                        acc.mediumCount,
                        acc.hardCount,
                        acc.coveredTopics.size(),
                        key.granularity() == ConceptGranularity.SKILL ? skillMeta.totalActiveTopics() : 1,
                        acc.firstAt,
                        acc.lastAt,
                        code,
                        params
                ));
            }
            checkpoints.add(new AttemptCheckpoint(attemptId, submittedAt, touchedEstimates));
        }

        return checkpoints;
    }

    private static int minGroupsPerAttempt(ConceptGranularity granularity) {
        return switch (granularity) {
            case SKILL -> 3;
            case TOPIC -> 2;
            case SUBTOPIC -> 1;
        };
    }

    private static double minWeightPerAttempt(ConceptGranularity granularity) {
        return switch (granularity) {
            case SKILL -> 2.40;
            case TOPIC -> 1.60;
            case SUBTOPIC -> 0.80;
        };
    }

    public Map<ConceptKey, ConceptEstimate> computeAll(
            List<AnswerObservation> assignedChronologicalAnswers,
            Map<UUID, SkillMetadata> skillMetadataById,
            AssessmentEvidenceProperties thresholds) {
        if (assignedChronologicalAnswers.isEmpty()) {
            return Map.of();
        }

        // 1. Sort deterministically by assignment chronology (startedAt ASC, attemptId ASC, questionId ASC)
        List<AnswerObservation> exposureOrdered = assignedChronologicalAnswers.stream()
                .sorted(Comparator.comparing(AnswerObservation::startedAt)
                        .thenComparing(AnswerObservation::attemptId)
                        .thenComparing(AnswerObservation::questionId))
                .toList();

        // 2. Compute global per-user encounter index k_i across STARTED + SUBMITTED assignments
        Map<UUID, Integer> groupEncounters = new HashMap<>();
        record WeightedObservation(AnswerObservation obs, double diffWeight, double expWeight) {
            double effectiveWeight() {
                return diffWeight * expWeight;
            }
        }

        List<WeightedObservation> submittedWeighted = new ArrayList<>();
        for (AnswerObservation obs : exposureOrdered) {
            UUID groupId = obs.questionGroupId() != null ? obs.questionGroupId() : obs.questionId();
            int encounter = groupEncounters.merge(groupId, 1, Integer::sum);
            if (obs.attemptStatus() == AttemptStatus.SUBMITTED) {
                submittedWeighted.add(new WeightedObservation(
                        obs,
                        difficultyWeight(obs.difficulty()),
                        exposureWeight(encounter)
                ));
            }
        }

        if (submittedWeighted.isEmpty()) {
            return Map.of();
        }

        // 3. Re-order graded SUBMITTED observations by submission chronology (submittedAt ASC, attemptId ASC, questionId ASC)
        List<WeightedObservation> gradedChronological = submittedWeighted.stream()
                .sorted(Comparator.comparing((WeightedObservation w) -> w.obs().submittedAt())
                        .thenComparing(w -> w.obs().attemptId())
                        .thenComparing(w -> w.obs().questionId()))
                .toList();

        // 4. Partition into ConceptKey buckets (no double-counting within a concept)
        Map<ConceptKey, List<WeightedObservation>> byConcept = new LinkedHashMap<>();
        for (WeightedObservation wo : gradedChronological) {
            AnswerObservation obs = wo.obs();
            byConcept.computeIfAbsent(new ConceptKey(ConceptGranularity.SKILL, obs.skillId()), k -> new ArrayList<>()).add(wo);
            if (obs.topicId() != null) {
                byConcept.computeIfAbsent(new ConceptKey(ConceptGranularity.TOPIC, obs.topicId()), k -> new ArrayList<>()).add(wo);
            }
            if (obs.subtopicId() != null) {
                byConcept.computeIfAbsent(new ConceptKey(ConceptGranularity.SUBTOPIC, obs.subtopicId()), k -> new ArrayList<>()).add(wo);
            }
        }

        // 5. Estimate each concept independently
        Map<ConceptKey, ConceptEstimate> results = new LinkedHashMap<>();
        for (Map.Entry<ConceptKey, List<WeightedObservation>> entry : byConcept.entrySet()) {
            ConceptKey key = entry.getKey();
            List<WeightedObservation> list = entry.getValue();

            Set<UUID> distinctGroups = new HashSet<>();
            Set<UUID> coveredTopics = new HashSet<>();
            EnumSet<Difficulty> distinctDifficulties = EnumSet.noneOf(Difficulty.class);
            int correctCount = 0;
            int easyCount = 0;
            int mediumCount = 0;
            int hardCount = 0;
            int saturatedAnswers = 0;
            double totalEffectiveCount = 0.0;
            Instant firstAt = null;
            Instant lastAt = null;

            Map<UUID, List<WeightedObservation>> byAttempt = new LinkedHashMap<>();
            for (WeightedObservation wo : list) {
                AnswerObservation obs = wo.obs();
                UUID groupId = obs.questionGroupId() != null ? obs.questionGroupId() : obs.questionId();
                distinctGroups.add(groupId);
                if (obs.topicId() != null) {
                    coveredTopics.add(obs.topicId());
                }
                distinctDifficulties.add(obs.difficulty());
                if (obs.correct()) {
                    correctCount++;
                }
                switch (obs.difficulty()) {
                    case EASY -> easyCount++;
                    case MEDIUM -> mediumCount++;
                    case HARD -> hardCount++;
                }
                if (wo.expWeight() == 0.0) {
                    saturatedAnswers++;
                }
                // Independent evidence uses exposure weight ONLY (never difficulty weight)
                totalEffectiveCount += wo.expWeight();
                if (firstAt == null || obs.submittedAt().isBefore(firstAt)) {
                    firstAt = obs.submittedAt();
                }
                if (lastAt == null || obs.submittedAt().isAfter(lastAt)) {
                    lastAt = obs.submittedAt();
                }
                byAttempt.computeIfAbsent(obs.attemptId(), k -> new ArrayList<>()).add(wo);
            }

            List<AttemptAggregate> contributing = new ArrayList<>();
            for (List<WeightedObservation> attemptObs : byAttempt.values()) {
                double wSum = 0.0;
                double sSum = 0.0;
                Set<UUID> attemptGroups = new HashSet<>();
                for (WeightedObservation wo : attemptObs) {
                    double w = wo.effectiveWeight();
                    wSum += w;
                    if (wo.obs().correct()) {
                        sSum += w;
                    }
                    if (wo.expWeight() > 0.0) {
                        attemptGroups.add(wo.obs().questionGroupId() != null ? wo.obs().questionGroupId() : wo.obs().questionId());
                    }
                }
                if (wSum > 0.0) {
                    contributing.add(new AttemptAggregate(wSum, sSum, (sSum / wSum) * 100.0, attemptGroups.size()));
                }
            }

            BigDecimal proficiency = null;
            if (!contributing.isEmpty()) {
                double num = 0.0;
                double den = 0.0;
                int mCount = contributing.size();
                for (int i = 0; i < mCount; i++) {
                    double decay = Math.pow(RECENCY_DECAY, mCount - 1 - i);
                    num += decay * contributing.get(i).scoreSum();
                    den += decay * contributing.get(i).weight();
                }
                if (den > 0.0) {
                    proficiency = BigDecimal.valueOf((num / den) * 100.0)
                            .setScale(2, RoundingMode.HALF_UP);
                }
            }

            List<AttemptAggregate> comparable = filterComparableAttempts(key.granularity(), contributing);
            BigDecimal consistency = computeSampleConsistency(comparable);
            CompetencyTrend trend = computeTrend(key.granularity(), comparable, distinctGroups.size());

            SkillMetadata skillMeta = key.granularity() == ConceptGranularity.SKILL
                    ? skillMetadataById.getOrDefault(key.conceptId(), new SkillMetadata(1, 1))
                    : new SkillMetadata(1, 1);

            EvidenceStatus status = classifyEvidence(
                    key.granularity(),
                    distinctGroups.size(),
                    totalEffectiveCount,
                    distinctDifficulties.size(),
                    coveredTopics.size(),
                    skillMeta,
                    thresholds
            );
            ProficiencyBand band = classifyBand(status, proficiency);

            CompetencyExplanationCode code = selectExplanationCode(
                    contributing.size(), status, proficiency, trend, saturatedAnswers, key.granularity(), coveredTopics.size(), skillMeta.totalActiveTopics()
            );

            Map<String, Object> params = new LinkedHashMap<>();
            params.put("distinctQuestionGroups", distinctGroups.size());
            params.put("effectiveQuestionCount", BigDecimal.valueOf(totalEffectiveCount).setScale(2, RoundingMode.HALF_UP));
            params.put("contributingAttempts", contributing.size());
            params.put("coveredTopics", coveredTopics.size());
            params.put("totalTopics", key.granularity() == ConceptGranularity.SKILL ? skillMeta.totalActiveTopics() : 1);
            params.put("saturatedAnswers", saturatedAnswers);

            results.put(key, new ConceptEstimate(
                    key,
                    proficiency,
                    status,
                    band,
                    trend,
                    consistency,
                    distinctGroups.size(),
                    BigDecimal.valueOf(totalEffectiveCount).setScale(2, RoundingMode.HALF_UP),
                    correctCount,
                    list.size(),
                    contributing.size(),
                    easyCount,
                    mediumCount,
                    hardCount,
                    coveredTopics.size(),
                    key.granularity() == ConceptGranularity.SKILL ? skillMeta.totalActiveTopics() : 1,
                    firstAt,
                    lastAt,
                    code,
                    params
            ));
        }

        return results;
    }

    public static double difficultyWeight(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 0.80;
            case MEDIUM -> 1.00;
            case HARD -> 1.25;
        };
    }

    public static double exposureWeight(int encounterIndex) {
        if (encounterIndex <= 1) {
            return 1.00;
        }
        if (encounterIndex == 2) {
            return 0.35;
        }
        if (encounterIndex == 3) {
            return 0.15;
        }
        return 0.00;
    }

    private List<AttemptAggregate> filterComparableAttempts(
            ConceptGranularity granularity,
            List<AttemptAggregate> contributing) {
        int minGroupsPerAttempt = switch (granularity) {
            case SKILL -> 3;
            case TOPIC -> 2;
            case SUBTOPIC -> 1;
        };
        double minWeightPerAttempt = switch (granularity) {
            case SKILL -> 2.40;
            case TOPIC -> 1.60;
            case SUBTOPIC -> 0.80;
        };
        return contributing.stream()
                .filter(a -> a.distinctGroups() >= minGroupsPerAttempt && a.weight() >= minWeightPerAttempt)
                .toList();
    }

    /**
     * Sample-stddev consistency (n - 1 denominator), deferred (null) when fewer
     * than 3 comparable attempts exist so sparse histories do not display noisy metrics.
     */
    private BigDecimal computeSampleConsistency(List<AttemptAggregate> comparable) {
        if (comparable.size() < 3) {
            return null;
        }
        double mean = comparable.stream().mapToDouble(AttemptAggregate::accuracyPct).average().orElse(0.0);
        double sqSum = 0.0;
        for (AttemptAggregate a : comparable) {
            double d = (a.accuracyPct() - mean) / 100.0;
            sqSum += d * d;
        }
        double sampleVar = sqSum / (comparable.size() - 1);
        double consistency = Math.max(0.0, Math.min(1.0, 1.0 - Math.sqrt(sampleVar)));
        return BigDecimal.valueOf(consistency).setScale(2, RoundingMode.HALF_UP);
    }

    private CompetencyTrend computeTrend(
            ConceptGranularity granularity,
            List<AttemptAggregate> comparable,
            int distinctGroups) {
        int minTotalDistinctGroups = granularity == ConceptGranularity.SUBTOPIC ? 2 : 4;
        if (comparable.size() < 2 || distinctGroups < minTotalDistinctGroups) {
            return CompetencyTrend.INSUFFICIENT_HISTORY;
        }
        int mid = comparable.size() / 2;
        double priorAvg = weightedWindowMean(comparable.subList(0, mid));
        double recentAvg = weightedWindowMean(comparable.subList(mid, comparable.size()));
        double delta = recentAvg - priorAvg;
        if (delta >= TREND_THRESHOLD_POINTS) {
            return CompetencyTrend.IMPROVING;
        }
        if (delta <= -TREND_THRESHOLD_POINTS) {
            return CompetencyTrend.DECLINING;
        }
        return CompetencyTrend.STABLE;
    }

    private double weightedWindowMean(List<AttemptAggregate> window) {
        double wSum = 0.0;
        double sSum = 0.0;
        for (AttemptAggregate a : window) {
            wSum += a.weight();
            sSum += a.scoreSum();
        }
        return wSum > 0.0 ? (sSum / wSum) * 100.0 : 0.0;
    }

    private EvidenceStatus classifyEvidence(
            ConceptGranularity granularity,
            int distinctGroups,
            double effectiveCount,
            int distinctDifficulties,
            int coveredTopics,
            SkillMetadata skillMeta,
            AssessmentEvidenceProperties thresholds) {
        if (distinctGroups == 0) {
            return EvidenceStatus.UNKNOWN;
        }
        return switch (granularity) {
            case SUBTOPIC -> (distinctGroups >= thresholds.getSubtopicMinQuestions()
                    && effectiveCount + 1e-6 >= thresholds.getSubtopicMinQuestions())
                    ? EvidenceStatus.MEASURED
                    : EvidenceStatus.INSUFFICIENT_EVIDENCE;
            case TOPIC -> (distinctGroups >= thresholds.getTopicMinQuestions()
                    && effectiveCount + 1e-6 >= thresholds.getTopicMinQuestions())
                    ? EvidenceStatus.MEASURED
                    : EvidenceStatus.INSUFFICIENT_EVIDENCE;
            case SKILL -> {
                if (distinctGroups < thresholds.getSkillMinQuestions()
                        || effectiveCount + 1e-6 < thresholds.getSkillMinQuestions()) {
                    yield EvidenceStatus.INSUFFICIENT_EVIDENCE;
                }
                int minTopicsRequired = 0;
                if (skillMeta.totalActiveTopics() > 0) {
                    int total = skillMeta.totalActiveTopics();
                    minTopicsRequired = (int) Math.ceil(total * thresholds.getSkillMinTopicCoverageRatio());
                    if (total >= 2) {
                        minTopicsRequired = Math.max(2, minTopicsRequired);
                    }
                    minTopicsRequired = Math.min(total, minTopicsRequired);
                }
                int minDiffsRequired = Math.min(
                        Math.max(1, skillMeta.availableDistinctDifficulties()),
                        thresholds.getSkillMinDistinctDifficulties());
                yield (coveredTopics >= minTopicsRequired && distinctDifficulties >= minDiffsRequired)
                        ? EvidenceStatus.MEASURED
                        : EvidenceStatus.INSUFFICIENT_EVIDENCE;
            }
        };
    }

    private ProficiencyBand classifyBand(EvidenceStatus status, BigDecimal proficiency) {
        if (status != EvidenceStatus.MEASURED || proficiency == null) {
            return ProficiencyBand.UNVERIFIED;
        }
        double score = proficiency.doubleValue();
        if (score >= 85.0) {
            return ProficiencyBand.STRONG_KNOWLEDGE;
        }
        if (score >= 70.0) {
            return ProficiencyBand.PROFICIENT;
        }
        if (score >= 50.0) {
            return ProficiencyBand.DEVELOPING;
        }
        return ProficiencyBand.FOUNDATIONAL;
    }

    private CompetencyExplanationCode selectExplanationCode(
            int contributingAttempts,
            EvidenceStatus status,
            BigDecimal proficiency,
            CompetencyTrend trend,
            int saturatedAnswers,
            ConceptGranularity granularity,
            int coveredTopics,
            int totalActiveTopics) {
        if (saturatedAnswers > 0 && status != EvidenceStatus.MEASURED) {
            return CompetencyExplanationCode.EVIDENCE_SATURATED_REPEATED_QUESTIONS;
        }
        if (status == EvidenceStatus.MEASURED && proficiency != null && proficiency.compareTo(BigDecimal.ZERO) == 0) {
            return CompetencyExplanationCode.MEASURED_ZERO_PROFICIENCY;
        }
        if (granularity == ConceptGranularity.SKILL && status != EvidenceStatus.MEASURED && totalActiveTopics >= 2 && coveredTopics < 2) {
            return CompetencyExplanationCode.INSUFFICIENT_TOPIC_BREADTH;
        }
        if (trend == CompetencyTrend.IMPROVING) {
            return CompetencyExplanationCode.COMPETENCY_IMPROVED_UNSEEN;
        }
        if (trend == CompetencyTrend.DECLINING) {
            return CompetencyExplanationCode.COMPETENCY_DECLINED;
        }
        if (trend == CompetencyTrend.STABLE) {
            return CompetencyExplanationCode.COMPETENCY_STABLE;
        }
        if (status == EvidenceStatus.MEASURED && contributingAttempts == 1) {
            return CompetencyExplanationCode.EVIDENCE_PROMOTED_TO_MEASURED;
        }
        return CompetencyExplanationCode.INITIAL_EVIDENCE_RECORDED;
    }
}
