package com.evolvia.backend.taxonomy.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SkillSummaryResponse(
        UUID id,
        String name,
        String category,
        int topicCount,
        int subtopicCount,
        long questionCount,
        int resourceCount,
        String evidenceStatus,
        BigDecimal score,
        List<PrerequisiteNodeResponse> prerequisites
) {
}
