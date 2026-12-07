package com.evolvia.backend.competency.dto;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CompetencyProfileDto(
        UUID conceptId,
        String conceptName,
        ConceptGranularity granularity,
        BigDecimal proficiencyScore,
        EvidenceStatus evidenceStatus,
        ProficiencyBand proficiencyBand,
        CompetencyTrend trend,
        BigDecimal consistencyScore,
        int distinctQuestionGroups,
        BigDecimal effectiveQuestionCount,
        int correctCount,
        int totalAnswers,
        int contributingAttempts,
        int easyCount,
        int mediumCount,
        int hardCount,
        int coveredTopics,
        int totalTopics,
        Instant firstAssessedAt,
        Instant lastAssessedAt,
        String algorithmVersion
) {
}
