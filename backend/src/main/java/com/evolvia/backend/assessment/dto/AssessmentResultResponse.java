package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import com.evolvia.backend.assessment.entity.AttemptStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssessmentResultResponse(
        UUID attemptId,
        UUID roleId,
        String roleName,
        AssessmentScopeType scopeType,
        UUID scopeId,
        String scopeLabel,
        AttemptStatus status,
        Instant startedAt,
        Instant submittedAt,
        int totalQuestions,
        int correctCount,
        int unansweredCount,
        BigDecimal overallScore,
        List<SkillScoreDto> skillScores,
        List<TopicScoreDto> topicScores,
        List<SubtopicScoreDto> subtopicScores,
        List<QuestionReviewDto> questionReviews,
        TargetedOutcomeDto targetedOutcome
) {
}
