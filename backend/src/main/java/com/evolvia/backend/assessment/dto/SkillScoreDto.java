package com.evolvia.backend.assessment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SkillScoreDto(
        UUID skillId,
        String skillName,
        BigDecimal score,
        int questionCount,
        EvidenceStatus evidenceStatus
) {
    public SkillScoreDto(UUID skillId, String skillName, BigDecimal score, int questionCount) {
        this(skillId, skillName, score, questionCount, EvidenceStatus.MEASURED);
    }
}
