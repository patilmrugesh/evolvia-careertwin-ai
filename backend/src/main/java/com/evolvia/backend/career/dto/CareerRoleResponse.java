package com.evolvia.backend.career.dto;

import java.util.List;
import java.util.UUID;

public record CareerRoleResponse(
        UUID id,
        String name,
        String description,
        long questionCount,
        List<CareerSkillSummaryResponse> skills
) {}

