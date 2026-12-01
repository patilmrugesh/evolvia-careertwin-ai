package com.evolvia.backend.taxonomy.dto;

import java.util.List;
import java.util.UUID;

public record SubtopicSummaryResponse(
        UUID id,
        UUID skillId,
        UUID topicId,
        String slug,
        String name,
        String description,
        String learningObjective,
        String difficulty,
        int displayOrder,
        long questionCount,
        String masteryStatus,
        List<PrerequisiteNodeResponse> prerequisites
) {
}
