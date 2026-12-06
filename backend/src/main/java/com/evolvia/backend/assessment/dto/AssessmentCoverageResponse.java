package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.AssessmentScopeType;

import java.util.UUID;

public record AssessmentCoverageResponse(
        AssessmentScopeType scopeType,
        UUID scopeId,
        String scopeName,
        int availableQuestions,
        int easyCount,
        int mediumCount,
        int hardCount,
        int coveredTopics,
        int totalTopics,
        int minimumRecommendedForMeasured,
        boolean canStart
) {
}
