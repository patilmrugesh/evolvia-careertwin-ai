package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.FeedbackRating;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SubmitResourceFeedbackRequest(
        @NotNull ConceptGranularity granularity,
        @NotNull UUID conceptId,
        UUID curatedResourceId,
        UUID discoveredResourceId,
        @NotNull FeedbackRating rating,
        @Size(max = 500) String comment
) {
}
