package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.diagnostic.entity.DiagnosticCategory;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AdaptiveRecommendationResponse(
        String strategyAlgorithmVersion,
        String rankingAlgorithmVersion,
        UUID roleId,
        String roleName,
        int availableMinutes,
        Map<ProviderCode, String> providerStatuses,
        List<AdaptiveConceptRecommendationDto> recommendations
) {
    public record AdaptiveConceptRecommendationDto(
            UUID conceptId,
            String conceptName,
            ConceptGranularity granularity,
            UUID parentSkillId,
            String parentSkillName,
            DiagnosticCategory diagnosticCategory,
            BigDecimal proficiencyScore,
            EvidenceStatus evidenceStatus,
            LearningStrategy selectedStrategy,
            int strategyScore,
            String reasonCode,
            String strategyExplanation,
            boolean consolidationBreakRecommended,
            boolean rotatedFromPrevious,
            int freshQuestionsAvailable,
            boolean reassessmentRecommended,
            String recommendedNextAction,
            List<String> possibleMisconceptions,
            List<RankedResourceDto> rankedResources
    ) {
    }

    public record RankedResourceDto(
            UUID curatedResourceId,
            UUID discoveredResourceId,
            ProviderCode providerCode,
            String title,
            String summary,
            String canonicalUrl,
            DiscoveredResourceType resourceType,
            ResourceDifficulty difficulty,
            Integer estimatedMinutes,
            boolean metadataVerified,
            String metadataStatus,
            String attributionText,
            String licenseName,
            double rankScore,
            double exposurePenalty,
            boolean skillLevelFallback
    ) {
    }
}
