package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.LearningStrategy;

import java.util.UUID;

public record AdaptiveTutorPromptResponse(
        UUID sessionId,
        String conceptName,
        LearningStrategy selectedStrategy,
        String prompt,
        String disclaimer
) {
}
