package com.evolvia.backend.competency.dto;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record CompetencyEventDto(
        UUID eventId,
        UUID attemptId,
        UUID conceptId,
        String conceptName,
        ConceptGranularity granularity,
        BigDecimal priorProficiency,
        BigDecimal newProficiency,
        EvidenceStatus priorEvidenceStatus,
        EvidenceStatus newEvidenceStatus,
        CompetencyTrend trend,
        String explanationCode,
        String explanation,
        Map<String, Object> explanationParams,
        String algorithmVersion,
        Instant createdAt
) {
}
