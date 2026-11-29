package com.evolvia.backend.skillgap.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SkillGapAnalysisResponse(
        UUID roleId,
        String roleName,
        String description,
        BigDecimal measuredMatch,
        BigDecimal assessmentCoverage,
        RoleEvidenceStatus evidenceStatus,
        int measuredSkillCount,
        int requiredSkillCount,
        int requirementMetCount,
        int needsImprovementCount,
        int unassessedCount,
        List<SkillGapItemResponse> skills
) {}

