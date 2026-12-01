package com.evolvia.backend.taxonomy.dto;

import java.util.List;
import java.util.UUID;

public record SubtopicDetailResponse(
        UUID id,
        UUID skillId,
        String skillName,
        UUID topicId,
        String topicName,
        String slug,
        String name,
        String description,
        String learningObjective,
        String difficulty,
        int displayOrder,
        long questionCount,
        String masteryStatus,
        List<PrerequisiteNodeResponse> prerequisites,
        List<PrerequisiteNodeResponse> unlocks,
        List<TaxonomyLearningResourceResponse> resources
) {
}
