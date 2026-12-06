package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import com.evolvia.backend.assessment.entity.AttemptStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssessmentAttemptResponse(
        UUID attemptId,
        UUID roleId,
        String roleName,
        AssessmentScopeType scopeType,
        UUID scopeId,
        String scopeLabel,
        Integer requestedQuestionCount,
        int availableQuestionCount,
        String coverageNotice,
        AttemptStatus status,
        Instant startedAt,
        List<AssessmentQuestionDto> questions
) {
}
