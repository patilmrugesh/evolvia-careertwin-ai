package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.QuestionOption;

import java.util.List;
import java.util.UUID;

/**
 * Post-submission question review including correct option and explanation.
 * Only constructed for SUBMITTED attempts.
 */
public record QuestionReviewDto(
        UUID questionId,
        UUID skillId,
        String skillName,
        Difficulty difficulty,
        String prompt,
        List<QuestionOption> options,
        String selectedOptionId,
        String correctOptionId,
        boolean correct,
        boolean unanswered,
        String explanation
) {}

