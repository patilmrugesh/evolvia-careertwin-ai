package com.evolvia.backend.skillgap.service;

import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.skillgap.dto.RoleEvidenceStatus;
import com.evolvia.backend.skillgap.dto.SkillGapItemResponse;

import java.math.BigDecimal;
import java.util.List;

/**
 * Shared internal evaluation result for a single career role, consumed by
 * both {@link SkillGapService} and {@code CareerRecommendationService}.
 */
public record RoleEvaluationResult(
        CareerRole role,
        BigDecimal measuredMatch,
        BigDecimal assessmentCoverage,
        BigDecimal coverageAdjustedScore,
        boolean eligibleForRanking,
        RoleEvidenceStatus evidenceStatus,
        int measuredSkillCount,
        int requiredSkillCount,
        int requirementMetCount,
        int needsImprovementCount,
        int unassessedCount,
        List<String> strengths,
        List<String> improvementAreas,
        List<String> unassessedSkills,
        List<SkillGapItemResponse> skills
) {}

