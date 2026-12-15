package com.evolvia.backend.diagnostic.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateReassessmentPlanRequest(
        UUID roleId,
        @NotEmpty(message = "At least one target concept is required")
        @Size(max = 5, message = "At most 5 target concepts are allowed")
        @Valid
        List<ReassessmentTargetRequest> targets,
        @Min(1) @Max(15)
        Integer questionCount
) {
}
