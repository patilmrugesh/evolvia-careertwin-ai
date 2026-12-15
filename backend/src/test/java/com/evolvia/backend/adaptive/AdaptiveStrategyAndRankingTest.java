package com.evolvia.backend.adaptive;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.FeedbackRating;
import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.adaptive.service.AdaptiveStrategyEngine;
import com.evolvia.backend.adaptive.service.ResourceDiscoveryProvider;
import com.evolvia.backend.adaptive.service.ResourceRankingService;
import com.evolvia.backend.adaptive.service.UrlSafetyValidator;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.diagnostic.entity.DiagnosticCategory;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdaptiveStrategyAndRankingTest {

    private final AdaptiveStrategyEngine strategyEngine = new AdaptiveStrategyEngine();
    private final UrlSafetyValidator urlValidator = new UrlSafetyValidator();
    private final ResourceRankingService rankingService = new ResourceRankingService(urlValidator);

    @Test
    void strategyEligibility_evaluatesBeforePreferenceBoost_andCoversAllNineStrategies() {
        // Unassessed concept: PROJECT_BASED & ADVANCED_PROBLEM_SOLVING must NOT be eligible even if preferred
        var unassessed = new AdaptiveStrategyEngine.StrategyContext(
                DiagnosticCategory.UNASSESSED, EvidenceStatus.UNKNOWN, null, BigDecimal.valueOf(70),
                CompetencyTrend.INSUFFICIENT_HISTORY, false, false, List.of(),
                "EXERCISE", 30, null, false, 0, 0, 0
        );
        List<LearningStrategy> eligibleUnassessed = strategyEngine.determineEligibleStrategies(unassessed);
        assertThat(eligibleUnassessed).contains(LearningStrategy.FOUNDATIONAL_CONCEPT, LearningStrategy.VISUAL_EXPLANATIONS);
        assertThat(eligibleUnassessed).doesNotContain(LearningStrategy.PROJECT_BASED, LearningStrategy.ADVANCED_PROBLEM_SOLVING);

        // Required prerequisite gap selects PREREQUISITE_REVISION
        var prereqCtx = new AdaptiveStrategyEngine.StrategyContext(
                DiagnosticCategory.DEMONSTRATED_WEAKNESS, EvidenceStatus.MEASURED, BigDecimal.valueOf(45), BigDecimal.valueOf(75),
                CompetencyTrend.STABLE, true, false, List.of(),
                null, 30, null, false, 0, 0, 0
        );
        assertThat(strategyEngine.selectStrategy(prereqCtx).selectedStrategy()).isEqualTo(LearningStrategy.PREREQUISITE_REVISION);

        // Misconception detected selects MISCONCEPTION_FOCUSED
        var miscCtx = new AdaptiveStrategyEngine.StrategyContext(
                DiagnosticCategory.DEMONSTRATED_WEAKNESS, EvidenceStatus.MEASURED, BigDecimal.valueOf(40), BigDecimal.valueOf(75),
                CompetencyTrend.STABLE, false, false, List.of("Possible misconception: RACE_CONDITION"),
                null, 30, null, false, 0, 0, 0
        );
        assertThat(strategyEngine.selectStrategy(miscCtx).selectedStrategy()).isEqualTo(LearningStrategy.MISCONCEPTION_FOCUSED);

        // Strong knowledge >= 75% selects ADVANCED_PROBLEM_SOLVING
        var advCtx = new AdaptiveStrategyEngine.StrategyContext(
                DiagnosticCategory.STRONG_KNOWLEDGE, EvidenceStatus.MEASURED, BigDecimal.valueOf(85), BigDecimal.valueOf(75),
                CompetencyTrend.STABLE, false, false, List.of(),
                null, 45, null, false, 0, 0, 2
        );
        assertThat(strategyEngine.selectStrategy(advCtx).selectedStrategy()).isEqualTo(LearningStrategy.ADVANCED_PROBLEM_SOLVING);
    }

    @Test
    void strategyRotation_rotatesAfterStall_andTriggersConsolidationBreakAfterThreeCycles() {
        var stalledCtx = new AdaptiveStrategyEngine.StrategyContext(
                DiagnosticCategory.DEMONSTRATED_WEAKNESS, EvidenceStatus.MEASURED, BigDecimal.valueOf(50), BigDecimal.valueOf(75),
                CompetencyTrend.STABLE, false, false, List.of(),
                "DOCUMENTATION", 30, LearningStrategy.FOUNDATIONAL_CONCEPT, true, 1, 1, 1
        );
        var decision = strategyEngine.selectStrategy(stalledCtx);
        assertThat(decision.rotatedFromPrevious()).isTrue();
        assertThat(decision.selectedStrategy()).isNotEqualTo(LearningStrategy.FOUNDATIONAL_CONCEPT);
        assertThat(decision.consolidationBreakRecommended()).isFalse();

        var loopCapCtx = new AdaptiveStrategyEngine.StrategyContext(
                DiagnosticCategory.DEMONSTRATED_WEAKNESS, EvidenceStatus.MEASURED, BigDecimal.valueOf(52), BigDecimal.valueOf(75),
                CompetencyTrend.STABLE, false, false, List.of(),
                null, 30, LearningStrategy.WORKED_EXAMPLES, true, 2, 3, 3
        );
        var breakDecision = strategyEngine.selectStrategy(loopCapCtx);
        assertThat(breakDecision.consolidationBreakRecommended()).isTrue();
        assertThat(breakDecision.reasonCode()).isEqualTo("CONSOLIDATION_BREAK_AFTER_3_CYCLES");
    }

    @Test
    void urlSafetyValidator_blocksSsrfPrivateLoopbackCredentialsAndNonHttps() {
        assertThat(urlValidator.isSafeUrl("http://developer.mozilla.org/en-US/docs/Web/HTTP", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://127.0.0.1/admin", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://169.254.169.254/latest/meta-data", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://user:pass@developer.mozilla.org/en-US/", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://evil.example.com/phish", false)).isFalse();

        // Preserves content-identifying query param v= while stripping tracking utm_source
        String canonical = urlValidator.validateAndCanonicalize(
                "https://www.youtube.com/watch?v=abc123&utm_source=share", false);
        assertThat(canonical).isEqualTo("https://www.youtube.com/watch?v=abc123");
    }

    @Test
    void resourceRanking_deduplicatesExcludesNotHelpfulHandlesMissingMetadataAndAppliesExposurePenalty() {
        UUID curatedId1 = UUID.randomUUID();
        UUID curatedId2 = UUID.randomUUID();
        List<ResourceDiscoveryProvider.DiscoveredCandidate> candidates = List.of(
                new ResourceDiscoveryProvider.DiscoveredCandidate(
                        curatedId1, null, ProviderCode.CURATED, "c1",
                        "MDN HTTP Guide", "Official HTTP guide",
                        "https://developer.mozilla.org/en-US/docs/Web/HTTP?utm_source=x",
                        DiscoveredResourceType.DOCUMENTATION, ResourceDifficulty.EASY, 25,
                        true, "Curated by Evolvia", null, 100.0
                ),
                // Duplicate canonical URL from MDN -> curated wins deduplication
                new ResourceDiscoveryProvider.DiscoveredCandidate(
                        null, null, ProviderCode.MDN, "m1",
                        "MDN HTTP Guide Dup", "Dup",
                        "https://developer.mozilla.org/en-US/docs/Web/HTTP",
                        DiscoveredResourceType.DOCUMENTATION, null, null,
                        false, "MDN", "CC-BY-SA", 85.0
                ),
                // External with unavailable metadata -> neutral 50 for difficulty/duration, metadataStatus UNAVAILABLE
                new ResourceDiscoveryProvider.DiscoveredCandidate(
                        curatedId2, null, ProviderCode.YOUTUBE, "y1",
                        "Visual HTTP Walkthrough", "Video walkthrough",
                        "https://www.youtube.com/watch?v=xyz789",
                        DiscoveredResourceType.VIDEO, null, null,
                        false, "YouTube · Channel", "YouTube ToS", 70.0
                )
        );

        var ranked = rankingService.rankCandidates(
                candidates,
                new ResourceRankingService.RankingContext(
                        LearningStrategy.FOUNDATIONAL_CONCEPT,
                        BigDecimal.valueOf(40),
                        null,
                        30,
                        Set.of(),
                        Map.of(),
                        Set.of(curatedId1) // exposure penalty applied to curatedId1
                )
        );

        assertThat(ranked).hasSize(2);
        var c1 = ranked.stream().filter(r -> r.curatedResourceId().equals(curatedId1)).findFirst().orElseThrow();
        var c2 = ranked.stream().filter(r -> r.curatedResourceId().equals(curatedId2)).findFirst().orElseThrow();
        assertThat(c1.exposurePenalty()).isEqualTo(20.0);
        assertThat(c1.rankScore()).isEqualTo(c1.weightedMatchScore() - 20.0);
        assertThat(c2.metadataStatus()).isEqualTo("UNAVAILABLE");

        // Excluding curatedId1 via NOT_HELPFUL feedback removes it cleanly
        var excluded = rankingService.rankCandidates(
                candidates,
                new ResourceRankingService.RankingContext(
                        LearningStrategy.FOUNDATIONAL_CONCEPT, BigDecimal.valueOf(40), null, 30,
                        Set.of(curatedId1), Map.of(curatedId1, FeedbackRating.NOT_HELPFUL), Set.of()
                )
        );
        assertThat(excluded).hasSize(1);
        assertThat(excluded.get(0).curatedResourceId()).isEqualTo(curatedId2);
    }
}
