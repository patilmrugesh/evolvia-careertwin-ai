package com.evolvia.backend.assessment.dto;

import com.evolvia.backend.competency.entity.ConceptGranularity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record TargetedOutcomeDto(
        UUID planId,
        List<TargetedConceptOutcomeDto> targets,
        String overallNextAction,
        String outcomeSummary
) {
    public record TargetedConceptOutcomeDto(
            ConceptGranularity granularity,
            UUID conceptId,
            String conceptName,
            BigDecimal beforeProficiency,
            EvidenceStatus beforeEvidenceStatus,
            BigDecimal afterProficiency,
            EvidenceStatus afterEvidenceStatus,
            BigDecimal proficiencyDelta,
            boolean comparableImprovement,
            boolean stalledProgress,
            String nextAction,
            String previousStrategy,
            String updatedStrategy,
            String strategyAdaptationExplanation
    ) {
    }
}
