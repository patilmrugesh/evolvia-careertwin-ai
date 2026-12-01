package com.evolvia.backend.taxonomy.dto;

import java.util.List;
import java.util.UUID;

public record TopicSummaryResponse(
        UUID id,
        UUID skillId,
        String slug,
        String name,
        String description,
        String learningObjective,
        String difficulty,
        int displayOrder,
        long questionCount,
        String masteryStatus,
        List<PrerequisiteNodeResponse> prerequisites,
        List<SubtopicSummaryResponse> subtopics,
        List<TaxonomyLearningResourceResponse> resources
) {
}
