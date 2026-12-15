package com.evolvia.backend.diagnostic.dto;

import com.evolvia.backend.diagnostic.entity.FreshnessStatus;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlanStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ReassessmentPlanResponse(
        UUID planId,
        UUID roleId,
        String roleName,
        ReassessmentPlanStatus status,
        String algorithmVersion,
        FreshnessStatus freshnessStatus,
        Map<String, Object> freshnessSummary,
        int requestedQuestionCount,
        int totalAllocatedQuestions,
        boolean canStart,
        List<ReassessmentTargetDto> targets,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt
) {
}
