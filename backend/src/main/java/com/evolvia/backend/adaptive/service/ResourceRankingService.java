package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.FeedbackRating;
import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic resource ranking engine (RESOURCE_RANK_V1).
 *
 * <p>Formula: {@code ResourceScore = WeightedMatchScore - ExposurePenalty}
 * where {@code ExposurePenalty >= 0} and excluded resources (NOT_HELPFUL feedback or below
 * minimum relevance) are filtered out explicitly prior to ranking.
 */
@Service
@RequiredArgsConstructor
public class ResourceRankingService {

    public static final String ALGORITHM_VERSION = "RESOURCE_RANK_V1";
    public static final double MIN_EXTERNAL_RELEVANCE = 50.0;

    private final UrlSafetyValidator urlValidator;

    public record RankingContext(
            LearningStrategy strategy,
            BigDecimal currentProficiency,
            String preferredFormat,
            int availableMinutes,
            Set<UUID> excludedResourceIds,
            Map<UUID, FeedbackRating> feedbackByResourceId,
            Set<UUID> previouslyAttemptedResourceIds
    ) {
    }

    public record RankedResource(
            UUID curatedResourceId,
            UUID discoveredResourceId,
            ProviderCode providerCode,
            String title,
            String summary,
            String canonicalUrl,
            String canonicalUrlHash,
            DiscoveredResourceType resourceType,
            ResourceDifficulty difficulty,
            Integer estimatedMinutes,
            boolean metadataVerified,
            String metadataStatus,
            String attributionText,
            String licenseName,
            double rankScore,
            double weightedMatchScore,
            double exposurePenalty,
            boolean skillLevelFallback
    ) {
    }

    public List<RankedResource> rankCandidates(
            List<ResourceDiscoveryProvider.DiscoveredCandidate> rawCandidates,
            RankingContext ctx) {
        Map<String, ResourceDiscoveryProvider.DiscoveredCandidate> deduped = new HashMap<>();
        Set<String> excludedHashes = new java.util.HashSet<>();
        for (ResourceDiscoveryProvider.DiscoveredCandidate c : rawCandidates) {
            if (!urlValidator.isSafeUrl(c.canonicalUrl(), false)) {
                continue;
            }
            String canonical = urlValidator.validateAndCanonicalize(c.canonicalUrl(), false);
            String hash = urlValidator.sha256(canonical);
            UUID resId = c.curatedResourceId() != null ? c.curatedResourceId() : c.discoveredResourceId();
            if (resId != null && ctx.excludedResourceIds().contains(resId)) {
                excludedHashes.add(hash);
                continue;
            }
            if (c.providerCode() != ProviderCode.CURATED && c.conceptMatchScore() < MIN_EXTERNAL_RELEVANCE) {
                continue;
            }
            deduped.merge(hash, c, (existing, incoming) ->
                    existing.providerCode() == ProviderCode.CURATED ? existing
                            : (incoming.conceptMatchScore() > existing.conceptMatchScore() ? incoming : existing));
        }
        excludedHashes.forEach(deduped::remove);

        List<RankedResource> ranked = new ArrayList<>(deduped.size());
        for (Map.Entry<String, ResourceDiscoveryProvider.DiscoveredCandidate> entry : deduped.entrySet()) {
            String hash = entry.getKey();
            ResourceDiscoveryProvider.DiscoveredCandidate c = entry.getValue();
            String canonical = urlValidator.validateAndCanonicalize(c.canonicalUrl(), false);

            double mConcept = clamp(c.conceptMatchScore());
            double mStrategy = scoreStrategyFit(c.resourceType(), ctx.strategy());
            double mDifficulty = scoreDifficultyFit(c.difficulty(), ctx.currentProficiency(), c.curatedResourceId() != null ? ctx.feedbackByResourceId().get(c.curatedResourceId()) : null);
            double mPref = scorePreferenceFit(c.resourceType(), ctx.preferredFormat());
            double mReliability = c.providerCode() == ProviderCode.CURATED || c.providerCode() == ProviderCode.MDN ? 100.0 : 75.0;
            double mDuration = scoreDurationFit(c.estimatedMinutes(), ctx.availableMinutes());
            double mFeedback = scoreFeedback(c, ctx.feedbackByResourceId());

            double weightedMatch = 0.25 * mConcept
                    + 0.20 * mStrategy
                    + 0.15 * mDifficulty
                    + 0.10 * mPref
                    + 0.10 * mReliability
                    + 0.10 * mDuration
                    + 0.10 * mFeedback;

            UUID resId = c.curatedResourceId() != null ? c.curatedResourceId() : c.discoveredResourceId();
            double exposurePenalty = (resId != null && ctx.previouslyAttemptedResourceIds().contains(resId)) ? 20.0 : 0.0;
            double finalScore = Math.max(0.0, round2(weightedMatch - exposurePenalty));

            String metaStatus = c.metadataVerified()
                    ? "VERIFIED"
                    : (c.difficulty() != null || c.estimatedMinutes() != null ? "ESTIMATED" : "UNAVAILABLE");

            ranked.add(new RankedResource(
                    c.curatedResourceId(),
                    c.discoveredResourceId(),
                    c.providerCode(),
                    c.title(),
                    c.summary(),
                    canonical,
                    hash,
                    c.resourceType(),
                    c.difficulty(),
                    c.estimatedMinutes(),
                    c.metadataVerified(),
                    metaStatus,
                    c.attributionText(),
                    c.licenseName(),
                    finalScore,
                    round2(weightedMatch),
                    exposurePenalty,
                    c.conceptMatchScore() < 80.0
            ));
        }

        ranked.sort(Comparator
                .comparingDouble(RankedResource::rankScore).reversed()
                .thenComparing(RankedResource::metadataVerified, Comparator.reverseOrder())
                .thenComparing(RankedResource::title));
        return ranked;
    }

    private double scoreStrategyFit(DiscoveredResourceType type, LearningStrategy strategy) {
        if (strategy == null || type == null) return 60.0;
        return switch (strategy) {
            case FOUNDATIONAL_CONCEPT, PREREQUISITE_REVISION ->
                    (type == DiscoveredResourceType.DOCUMENTATION || type == DiscoveredResourceType.TUTORIAL) ? 100.0 : 65.0;
            case WORKED_EXAMPLES ->
                    (type == DiscoveredResourceType.TUTORIAL || type == DiscoveredResourceType.Q_AND_A) ? 100.0 : 65.0;
            case VISUAL_EXPLANATIONS ->
                    (type == DiscoveredResourceType.VIDEO) ? 100.0 : 55.0;
            case GUIDED_PRACTICE, INTERACTIVE_EXERCISES ->
                    (type == DiscoveredResourceType.INTERACTIVE || type == DiscoveredResourceType.EXERCISE) ? 100.0 : 60.0;
            case MISCONCEPTION_FOCUSED ->
                    (type == DiscoveredResourceType.Q_AND_A || type == DiscoveredResourceType.DOCUMENTATION || type == DiscoveredResourceType.TUTORIAL) ? 95.0 : 65.0;
            case PROJECT_BASED ->
                    (type == DiscoveredResourceType.PROJECT_REPO || type == DiscoveredResourceType.EXERCISE) ? 100.0 : 60.0;
            case ADVANCED_PROBLEM_SOLVING ->
                    (type == DiscoveredResourceType.EXERCISE || type == DiscoveredResourceType.PROJECT_REPO || type == DiscoveredResourceType.DOCUMENTATION) ? 95.0 : 65.0;
        };
    }

    private double scoreDifficultyFit(ResourceDifficulty diff, BigDecimal proficiency, FeedbackRating priorFeedback) {
        if (diff == null) {
            return 50.0; // Unavailable metadata never fabricated
        }
        double prof = proficiency != null ? proficiency.doubleValue() : 30.0;
        ResourceDifficulty target = prof < 45.0 ? ResourceDifficulty.EASY
                : (prof < 75.0 ? ResourceDifficulty.MEDIUM : ResourceDifficulty.HARD);
        if (priorFeedback == FeedbackRating.TOO_HARD && target != ResourceDifficulty.EASY) {
            target = ResourceDifficulty.EASY;
        } else if (priorFeedback == FeedbackRating.TOO_EASY && target != ResourceDifficulty.HARD) {
            target = ResourceDifficulty.HARD;
        }
        if (diff == target) return 100.0;
        if (Math.abs(diff.ordinal() - target.ordinal()) == 1) return 60.0;
        return 25.0;
    }

    private double scorePreferenceFit(DiscoveredResourceType type, String preferredFormat) {
        if (preferredFormat == null || preferredFormat.isBlank() || type == null) return 50.0;
        return type.name().equalsIgnoreCase(preferredFormat.trim()) ? 100.0 : 50.0;
    }

    private double scoreDurationFit(Integer estimatedMinutes, int availableMinutes) {
        if (estimatedMinutes == null || estimatedMinutes <= 0) {
            return 50.0; // Unavailable metadata
        }
        if (estimatedMinutes <= availableMinutes) return 100.0;
        if (estimatedMinutes <= availableMinutes * 1.5) return 70.0;
        return 35.0;
    }

    private double scoreFeedback(ResourceDiscoveryProvider.DiscoveredCandidate c, Map<UUID, FeedbackRating> feedback) {
        UUID id = c.curatedResourceId() != null ? c.curatedResourceId() : c.discoveredResourceId();
        if (id == null || !feedback.containsKey(id)) return 50.0;
        return switch (feedback.get(id)) {
            case HELPFUL -> 100.0;
            case TOO_EASY, TOO_HARD -> 30.0;
            case NOT_HELPFUL -> 0.0;
        };
    }

    private double clamp(double v) {
        return Math.max(0.0, Math.min(100.0, v));
    }

    private double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
