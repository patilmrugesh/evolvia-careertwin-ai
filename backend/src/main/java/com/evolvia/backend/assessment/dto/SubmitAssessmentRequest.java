package com.evolvia.backend.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record SubmitAssessmentRequest(
        @NotNull(message = "attemptId is required")
        UUID attemptId,

        @NotNull(message = "answers list is required")
        @Valid
        List<SubmitAnswerItemDto> answers
) {}

