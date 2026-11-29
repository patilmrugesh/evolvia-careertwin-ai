package com.evolvia.backend.assessment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SkillScoreDto(
        UUID skillId,
        String skillName,
        BigDecimal score,
        int questionCount
) {}

