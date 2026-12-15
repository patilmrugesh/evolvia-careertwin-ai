package com.evolvia.backend.adaptive.dto;

import com.evolvia.backend.adaptive.entity.LearningSessionStatus;
import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.ConceptGranularity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LearningSessionResponse(
        UUID sessionId,
        UUID roleId,
        ConceptGranularity granularity,
        UUID conceptId,
        String conceptName,
        LearningStrategy selectedStrategy,
        String strategyAlgorithmVersion,
        String strategyExplanation,
        String learningObjective,
        UUID curatedResourceId,
        UUID discoveredResourceId,
        String resourceTitle,
        String resourceUrl,
        String resourceProvider,
        int availableMinutes,
        Integer reportedMinutes,
        String practiceNotes,
        LearningSessionStatus status,
        UUID linkedReassessmentPlanId,
        BigDecimal beforeProficiency,
        EvidenceStatus beforeEvidenceStatus,
        BigDecimal afterProficiency,
        EvidenceStatus afterEvidenceStatus,
        String nextActionCode,
        Instant createdAt,
        Instant completedAt
) {
}
