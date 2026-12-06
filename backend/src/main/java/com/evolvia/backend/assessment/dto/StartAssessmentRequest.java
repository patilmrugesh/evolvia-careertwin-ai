package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.UUID;

public record StartAssessmentRequest(
        UUID roleId,
        AssessmentScopeType scopeType,
        UUID scopeId,
        @Min(1) @Max(60) Integer questionCount
) {
    public StartAssessmentRequest(UUID roleId) {
        this(roleId, null, null, null);
    }
}
