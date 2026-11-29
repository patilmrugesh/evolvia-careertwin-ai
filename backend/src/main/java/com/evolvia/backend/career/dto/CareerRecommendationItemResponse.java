package com.evolvia.backend.career.dto;

import com.evolvia.backend.skillgap.dto.RoleEvidenceStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CareerRecommendationItemResponse(
        UUID roleId,
        String roleName,
        String description,
        BigDecimal measuredMatch,
        BigDecimal assessmentCoverage,
        BigDecimal coverageAdjustedScore,
        boolean eligibleForRanking,
        Integer rank,
        RoleEvidenceStatus evidenceStatus,
        int measuredSkillCount,
        int requiredSkillCount,
        boolean interestAligned,
        List<String> strengths,
        List<String> improvementAreas,
        List<String> unassessedSkills,
        String summary
) {}

