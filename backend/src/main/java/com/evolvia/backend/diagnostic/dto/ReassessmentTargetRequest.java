package com.evolvia.backend.diagnostic.dto;

import com.evolvia.backend.competency.entity.ConceptGranularity;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ReassessmentTargetRequest(
        @NotNull(message = "granularity is required")
        ConceptGranularity granularity,
        @NotNull(message = "conceptId is required")
        UUID conceptId
) {
}
