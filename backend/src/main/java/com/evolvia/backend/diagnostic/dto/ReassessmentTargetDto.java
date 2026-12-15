package com.evolvia.backend.diagnostic.dto;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.diagnostic.entity.FreshnessStatus;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record ReassessmentTargetDto(
        UUID conceptId,
        String conceptName,
        ConceptGranularity granularity,
        int targetOrder,
        BigDecimal priorityScore,
        String reasonCode,
        Map<String, Object> reasonParams,
        int allocatedQuestionCount,
        FreshnessStatus freshnessStatus,
        BigDecimal beforeProficiency,
        EvidenceStatus beforeEvidenceStatus,
        BigDecimal afterProficiency,
        EvidenceStatus afterEvidenceStatus
) {
}
