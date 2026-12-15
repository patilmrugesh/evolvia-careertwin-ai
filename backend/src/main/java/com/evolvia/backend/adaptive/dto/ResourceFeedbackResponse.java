package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.FeedbackRating;
import com.evolvia.backend.competency.entity.ConceptGranularity;

import java.time.Instant;
import java.util.UUID;

public record ResourceFeedbackResponse(
        UUID feedbackId,
        ConceptGranularity granularity,
        UUID conceptId,
        UUID resourceId,
        FeedbackRating rating,
        String comment,
        boolean active,
        Instant updatedAt
) {
}
