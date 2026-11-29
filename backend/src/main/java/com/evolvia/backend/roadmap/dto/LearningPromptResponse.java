package com.evolvia.backend.roadmap.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record LearningPromptResponse(
        UUID roadmapId,
        UUID skillId,
        String skillName,
        String roleName,
        BigDecimal measuredScore,
        BigDecimal requiredLevel,
        String preferredFormat,
        String prompt,
        String disclaimer
) {}

