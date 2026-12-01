package com.evolvia.backend.taxonomy.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CareerTaxonomySkillResponse(
        UUID skillId,
        String skillName,
        String category,
        BigDecimal weight,
        BigDecimal requiredLevel,
        String evidenceStatus,
        BigDecimal score,
        List<PrerequisiteNodeResponse> prerequisites,
        List<TopicSummaryResponse> topics
) {
}
