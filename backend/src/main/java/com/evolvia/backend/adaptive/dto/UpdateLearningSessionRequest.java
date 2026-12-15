package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.LearningSessionStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateLearningSessionRequest(
        @NotNull LearningSessionStatus status,
        @Min(1) @Max(600) Integer reportedMinutes,
        @Size(max = 2000) String practiceNotes,
        UUID linkedReassessmentPlanId
) {
}
