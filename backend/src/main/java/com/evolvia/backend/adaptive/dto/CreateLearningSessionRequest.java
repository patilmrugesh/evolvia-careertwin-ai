package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateLearningSessionRequest(
        UUID roleId,
        @NotNull ConceptGranularity granularity,
        @NotNull UUID conceptId,
        LearningStrategy selectedStrategy,
        UUID curatedResourceId,
        UUID discoveredResourceId,
        @Min(5) @Max(240) Integer availableMinutes,
        @Size(max = 64) String clientRequestId
) {
}
