package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.diagnostic.entity.DiagnosticCategory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure deterministic strategy selection and adaptation engine (ADAPTIVE_STRATEGY_V1).
 *
 * <p>Scoring formula:
 * {@code StrategyScore = BaseFit + min(25, SignalBoost + PreferenceBoost) - RepeatPenalty}.
 * Eligibility is evaluated before scoring so preferences never promote an inappropriate strategy.
 */
@Service
public class AdaptiveStrategyEngine {

    public static final String ALGORITHM_VERSION = "ADAPTIVE_STRATEGY_V1";
    public static final int MAX_COMBINED_BOOST = 25;
    public static final int MAX_UNSUCCESSFUL_CYCLES_BEFORE_BREAK = 3;

    public record StrategyContext(
            DiagnosticCategory category,
            EvidenceStatus evidenceStatus,
            BigDecimal proficiencyScore,
            BigDecimal targetScore,
            CompetencyTrend trend,
            boolean hasWeakRequiredPrerequisite,
            boolean hasRepeatedPrerequisiteStruggle,
            List<String> possibleMisconceptions,
            String preferredFormat,
            int availableMinutes,
            LearningStrategy lastUsedStrategy,
            boolean lastCycleStalled,
            int priorNonImprovingUsesOfLastStrategy,
            int completedUnsuccessfulCycles,
            int completedSessionsCount
    ) {
    }

    public record StrategyDecision(
            String algorithmVersion,
            LearningStrategy selectedStrategy,
            int score,
            String reasonCode,
            String explanation,
            boolean consolidationBreakRecommended,
            boolean rotatedFromPrevious,
            Map<LearningStrategy, Integer> candidateScores
    ) {
    }

    public StrategyDecision selectStrategy(StrategyContext ctx) {
        List<LearningStrategy> eligible = determineEligibleStrategies(ctx);
        if (eligible.isEmpty()) {
            eligible = List.of(LearningStrategy.FOUNDATIONAL_CONCEPT);
        }

        boolean shouldRotate = ctx.lastCycleStalled()
                && ctx.lastUsedStrategy() != null
                && eligible.size() > 1;

        List<LearningStrategy> candidates = shouldRotate
                ? eligible.stream().filter(s -> s != ctx.lastUsedStrategy()).toList()
                : eligible;
        if (candidates.isEmpty()) {
            candidates = eligible;
        }

        Map<LearningStrategy, Integer> scores = new EnumMap<>(LearningStrategy.class);
        LearningStrategy best = null;
        int bestScore = Integer.MIN_VALUE;

        for (LearningStrategy s : candidates) {
            int baseFit = computeBaseFit(s, ctx);
            int signalBoost = computeSignalBoost(s, ctx);
            int prefBoost = computePreferenceBoost(s, ctx.preferredFormat());
            int combinedBoost = Math.min(MAX_COMBINED_BOOST, signalBoost + prefBoost);
            int repeatPenalty = computeRepeatPenalty(s, ctx);
            int total = Math.max(0, Math.min(100, baseFit + combinedBoost - repeatPenalty));
            scores.put(s, total);

            if (total > bestScore || (total == bestScore && best != null && s.ordinal() < best.ordinal())) {
                bestScore = total;
                best = s;
            }
        }

        boolean consolidationBreak = ctx.completedUnsuccessfulCycles() >= MAX_UNSUCCESSFUL_CYCLES_BEFORE_BREAK;
        boolean rotated = ctx.lastUsedStrategy() != null && best != ctx.lastUsedStrategy() && ctx.lastCycleStalled();
        String reasonCode = resolveReasonCode(best, ctx, rotated, consolidationBreak, eligible.size() <= 1);
        String explanation = buildExplanation(best, ctx, rotated, consolidationBreak);

        return new StrategyDecision(
                ALGORITHM_VERSION,
                best,
                bestScore,
                reasonCode,
                explanation,
                consolidationBreak,
                rotated,
                scores
        );
    }

    public List<LearningStrategy> determineEligibleStrategies(StrategyContext ctx) {
        List<LearningStrategy> out = new ArrayList<>();
        double prof = ctx.proficiencyScore() != null ? ctx.proficiencyScore().doubleValue() : 0.0;
        boolean measured = ctx.evidenceStatus() == EvidenceStatus.MEASURED;

        if (ctx.hasWeakRequiredPrerequisite() || ctx.hasRepeatedPrerequisiteStruggle()) {
            out.add(LearningStrategy.PREREQUISITE_REVISION);
        }
        if (ctx.possibleMisconceptions() != null && !ctx.possibleMisconceptions().isEmpty()) {
            out.add(LearningStrategy.MISCONCEPTION_FOCUSED);
        }
        if (!measured || prof < 60.0) {
            out.add(LearningStrategy.FOUNDATIONAL_CONCEPT);
        }
        if (measured && prof < 75.0) {
            out.add(LearningStrategy.WORKED_EXAMPLES);
        }
        if (!measured || prof < 80.0) {
            out.add(LearningStrategy.VISUAL_EXPLANATIONS);
        }
        if (measured && prof >= 35.0 && prof < 85.0) {
            out.add(LearningStrategy.GUIDED_PRACTICE);
            out.add(LearningStrategy.INTERACTIVE_EXERCISES);
        }
        if (measured && (prof >= 55.0 || (ctx.completedSessionsCount() >= 1 && prof >= 45.0))) {
            out.add(LearningStrategy.PROJECT_BASED);
        }
        if (measured && prof >= 70.0) {
            out.add(LearningStrategy.ADVANCED_PROBLEM_SOLVING);
        }
        return out;
    }

    private int computeBaseFit(LearningStrategy s, StrategyContext ctx) {
        double prof = ctx.proficiencyScore() != null ? ctx.proficiencyScore().doubleValue() : 0.0;
        boolean measured = ctx.evidenceStatus() == EvidenceStatus.MEASURED;

        return switch (s) {
            case PREREQUISITE_REVISION -> ctx.hasRepeatedPrerequisiteStruggle() ? 65 : 60;
            case MISCONCEPTION_FOCUSED -> 58;
            case FOUNDATIONAL_CONCEPT -> (!measured || prof < 45.0) ? 55 : 42;
            case WORKED_EXAMPLES -> (measured && prof >= 40.0 && prof < 65.0) ? 52 : 45;
            case VISUAL_EXPLANATIONS -> (!measured || prof < 60.0) ? 46 : 40;
            case GUIDED_PRACTICE -> (measured && prof >= 50.0 && prof < 75.0) ? 54 : 44;
            case INTERACTIVE_EXERCISES -> (measured && prof >= 45.0 && prof < 75.0) ? 50 : 44;
            case PROJECT_BASED -> (measured && prof >= 65.0) ? 52 : 42;
            case ADVANCED_PROBLEM_SOLVING -> (measured && prof >= 75.0) ? 56 : 46;
        };
    }

    private int computeSignalBoost(LearningStrategy s, StrategyContext ctx) {
        int boost = 0;
        if (ctx.lastCycleStalled() && (s == LearningStrategy.WORKED_EXAMPLES
                || s == LearningStrategy.INTERACTIVE_EXERCISES
                || s == LearningStrategy.MISCONCEPTION_FOCUSED)) {
            boost += 18;
        }
        if (ctx.trend() == CompetencyTrend.DECLINING
                && (s == LearningStrategy.PREREQUISITE_REVISION || s == LearningStrategy.MISCONCEPTION_FOCUSED)) {
            boost += 15;
        }
        if (ctx.availableMinutes() <= 30
                && (s == LearningStrategy.INTERACTIVE_EXERCISES || s == LearningStrategy.GUIDED_PRACTICE)) {
            boost += 10;
        }
        return Math.min(20, boost);
    }

    private int computePreferenceBoost(LearningStrategy s, String preferredFormat) {
        if (preferredFormat == null || preferredFormat.isBlank()) {
            return 0;
        }
        String pref = preferredFormat.trim().toUpperCase(Locale.ROOT);
        boolean matches = switch (pref) {
            case "VIDEO" -> s == LearningStrategy.VISUAL_EXPLANATIONS;
            case "INTERACTIVE", "EXERCISE" -> s == LearningStrategy.INTERACTIVE_EXERCISES || s == LearningStrategy.GUIDED_PRACTICE;
            case "DOCUMENTATION" -> s == LearningStrategy.FOUNDATIONAL_CONCEPT;
            case "TUTORIAL" -> s == LearningStrategy.WORKED_EXAMPLES;
            default -> false;
        };
        return matches ? 15 : 0;
    }

    private int computeRepeatPenalty(LearningStrategy s, StrategyContext ctx) {
        if (ctx.lastUsedStrategy() == s && ctx.priorNonImprovingUsesOfLastStrategy() >= 2) {
            return 45;
        }
        if (ctx.lastUsedStrategy() == s && ctx.lastCycleStalled()) {
            return 25;
        }
        return 0;
    }

    private String resolveReasonCode(
            LearningStrategy best,
            StrategyContext ctx,
            boolean rotated,
            boolean consolidationBreak,
            boolean limitedAlternatives) {
        if (consolidationBreak) {
            return "CONSOLIDATION_BREAK_AFTER_3_CYCLES";
        }
        if (rotated) {
            return "STRATEGY_ROTATED_AFTER_STALL";
        }
        if (best == LearningStrategy.PREREQUISITE_REVISION) {
            return "REQUIRED_PREREQUISITE_GAP";
        }
        if (best == LearningStrategy.MISCONCEPTION_FOCUSED) {
            return "RECURRING_MISCONCEPTION_DETECTED";
        }
        if (ctx.evidenceStatus() != EvidenceStatus.MEASURED) {
            return "DIAGNOSTIC_FOUNDATION_NEEDED";
        }
        if (limitedAlternatives) {
            return "LIMITED_ALTERNATIVE_STRATEGIES";
        }
        return "PROFICIENCY_AND_CONTEXT_FIT";
    }

    private String buildExplanation(
            LearningStrategy best,
            StrategyContext ctx,
            boolean rotated,
            boolean consolidationBreak) {
        if (consolidationBreak) {
            return "3 comparable learning-reassessment cycles have not yet reached target; pausing automatic reassessment loops and recommending consolidation with "
                    + best.name().replace('_', ' ').toLowerCase(Locale.ROOT) + ".";
        }
        if (rotated && ctx.lastUsedStrategy() != null) {
            return "Adapted strategy from " + ctx.lastUsedStrategy().name().replace('_', ' ').toLowerCase(Locale.ROOT)
                    + " to " + best.name().replace('_', ' ').toLowerCase(Locale.ROOT)
                    + " after comparable reassessment showed stalled progress (< 5.00% gain).";
        }
        if (best == LearningStrategy.PREREQUISITE_REVISION) {
            return "Selected prerequisite revision because a required foundation concept is currently weak or unassessed.";
        }
        if (best == LearningStrategy.MISCONCEPTION_FOCUSED) {
            return "Selected misconception-focused learning based on recurring distractor patterns across independent questions.";
        }
        if (ctx.evidenceStatus() != EvidenceStatus.MEASURED) {
            return "Evidence is currently insufficient/unassessed; pairing foundational review with a diagnostic assessment rather than assuming weakness.";
        }
        return "Selected " + best.name().replace('_', ' ').toLowerCase(Locale.ROOT)
                + " based on current proficiency ("
                + (ctx.proficiencyScore() != null ? ctx.proficiencyScore().toPlainString() + "%" : "UNKNOWN")
                + ") and study context.";
    }
}
