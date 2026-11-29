package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.QuestionOption;

import java.util.List;
import java.util.UUID;

/**
 * Client-safe question representation.
 * Never includes {@code correctOptionId} or {@code explanation}.
 */
public record AssessmentQuestionDto(
        UUID id,
        UUID skillId,
        String skillName,
        Difficulty difficulty,
        String prompt,
        List<QuestionOption> options
) {}

