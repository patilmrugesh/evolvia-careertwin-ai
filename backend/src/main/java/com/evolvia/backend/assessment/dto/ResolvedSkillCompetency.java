package com.evolvia.backend.assessment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Latest validated competency for a single skill across SUBMITTED attempts.
 * {@code score}, {@code sourceAttemptId}, and {@code assessedAt} are null when
 * {@code status == UNKNOWN}.
 */
public record ResolvedSkillCompetency(
        UUID skillId,
        String skillName,
        EvidenceStatus status,
        BigDecimal score,
        UUID sourceAttemptId,
        Instant assessedAt,
        Integer questionCount
) {
    public static ResolvedSkillCompetency unknown(UUID skillId, String skillName) {
        return new ResolvedSkillCompetency(skillId, skillName, EvidenceStatus.UNKNOWN, null, null, null, null);
    }
}

