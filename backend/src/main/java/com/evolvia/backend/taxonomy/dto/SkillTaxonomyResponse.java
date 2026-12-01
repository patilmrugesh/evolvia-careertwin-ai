package com.evolvia.backend.taxonomy.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SkillTaxonomyResponse(
        UUID id,
        String name,
        String category,
        String evidenceStatus,
        BigDecimal score,
        long questionCount,
        List<PrerequisiteNodeResponse> prerequisites,
        List<TopicSummaryResponse> topics,
        List<TaxonomyLearningResourceResponse> skillLevelResources
) {
}
