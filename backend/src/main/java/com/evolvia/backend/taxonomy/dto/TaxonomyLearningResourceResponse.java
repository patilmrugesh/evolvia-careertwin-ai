package com.evolvia.backend.taxonomy.dto;

import java.util.UUID;

public record TaxonomyLearningResourceResponse(
        UUID id,
        String title,
        String provider,
        String resourceType,
        String url,
        String difficulty,
        int estimatedMinutes,
        String learningObjective,
        UUID topicId,
        UUID subtopicId
) {
}
