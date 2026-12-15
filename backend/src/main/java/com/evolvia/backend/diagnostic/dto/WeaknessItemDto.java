package com.evolvia.backend.diagnostic.dto;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;
import com.evolvia.backend.diagnostic.entity.DiagnosticAction;
import com.evolvia.backend.diagnostic.entity.DiagnosticCategory;
import com.evolvia.backend.diagnostic.entity.FreshnessStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record WeaknessItemDto(
        UUID conceptId,
        String conceptName,
        ConceptGranularity granularity,
        UUID parentSkillId,
        String parentSkillName,
        DiagnosticCategory diagnosticCategory,
        boolean decliningFlag,
        boolean inconsistentFlag,
        BigDecimal priorityScore,
        BigDecimal diagnosticNeedScore,
        BigDecimal proficiencyScore,
        BigDecimal targetScore,
        EvidenceStatus evidenceStatus,
        ProficiencyBand proficiencyBand,
        CompetencyTrend trend,
        BigDecimal consistencyScore,
        int recurringMissedGroups,
        int blockedDownstreamCount,
        String blockingPrerequisiteName,
        List<String> possibleMisconceptions,
        FreshnessStatus freshnessStatus,
        int unseenQuestionsAvailable,
        int lowExposureQuestionsAvailable,
        int saturatedQuestionsCount,
        DiagnosticAction recommendedAction,
        String explanation
) {
}
