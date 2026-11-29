package com.evolvia.backend.career.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CareerSkillSummaryResponse(
        UUID skillId,
        String skillName,
        String category,
        BigDecimal weight,
        BigDecimal requiredLevel
) {}

