package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.AttemptStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssessmentResultResponse(
        UUID attemptId,
        UUID roleId,
        String roleName,
        AttemptStatus status,
        Instant startedAt,
        Instant submittedAt,
        int totalQuestions,
        int correctCount,
        int unansweredCount,
        BigDecimal overallScore,
        List<SkillScoreDto> skillScores,
        List<QuestionReviewDto> questionReviews
) {}

