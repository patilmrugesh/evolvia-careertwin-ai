package com.evolvia.backend.assessment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SubmitAnswerItemDto(
        @NotNull(message = "questionId is required")
        UUID questionId,

        @Size(max = 30, message = "optionId must be at most 30 characters")
        String optionId
) {}

