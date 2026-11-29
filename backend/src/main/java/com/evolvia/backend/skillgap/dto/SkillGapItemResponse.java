package com.evolvia.backend.skillgap.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SkillGapItemResponse(
        UUID skillId,
        String skillName,
        String category,
        BigDecimal requiredLevel,
        BigDecimal measuredScore,
        BigDecimal weight,
        SkillGapStatus status,
        BigDecimal gap,
        BigDecimal priority,
        UUID sourceAttemptId,
        Instant assessedAt,
        String recommendationNote
) {}

