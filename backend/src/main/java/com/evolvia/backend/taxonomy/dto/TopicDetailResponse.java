package com.evolvia.backend.taxonomy.dto;

import java.util.List;
import java.util.UUID;

public record TopicDetailResponse(
        UUID id,
        UUID skillId,
        String skillName,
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
        List<SubtopicSummaryResponse> subtopics,
        List<TaxonomyLearningResourceResponse> resources
) {
}
