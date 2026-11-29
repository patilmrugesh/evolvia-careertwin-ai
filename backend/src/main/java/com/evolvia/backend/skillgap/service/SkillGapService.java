package com.evolvia.backend.skillgap.service;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.service.CompetencyResolutionService;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.skillgap.dto.RoleEvidenceStatus;
import com.evolvia.backend.skillgap.dto.SkillGapAnalysisResponse;
import com.evolvia.backend.skillgap.dto.SkillGapItemResponse;
import com.evolvia.backend.skillgap.dto.SkillGapStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Computes deterministic skill-gap analysis and weighted role achievement metrics.
 *
 * <p>Formulas:
 * <ul>
 *   <li>{@code achievement = min(studentScore / requiredLevel, 1)}</li>
 *   <li>{@code weightedContribution = weight * achievement}</li>
 *   <li>{@code assessmentCoverage = measuredWeight / totalWeight * 100}</li>
 *   <li>{@code measuredMatch = sum(weightedContribution) / measuredWeight * 100} (null if measuredWeight == 0)</li>
 *   <li>{@code coverageAdjustedScore = sum(weightedContribution) / totalWeight * 100} (null if measuredWeight == 0)</li>
 *   <li>{@code gap = max(requiredLevel - studentScore, 0)} (null if UNKNOWN)</li>
 *   <li>{@code priority = weight * gap / requiredLevel} (null if UNKNOWN)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class SkillGapService {

    public static final BigDecimal COVERAGE_THRESHOLD = new BigDecimal("60.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int INTERMEDIATE_SCALE = 8;

    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final CompetencyResolutionService competencyResolutionService;

    @Transactional(readOnly = true)
    public SkillGapAnalysisResponse analyzeRoleSkillGaps(UUID userId, UUID roleId) {
        CareerRole role = careerRoleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Career role not found"));

        List<RoleSkill> roleSkills = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(roleId);
        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(userId);

        RoleEvaluationResult eval = evaluateRole(role, roleSkills, latestBySkill);
        return new SkillGapAnalysisResponse(
                eval.role().getId(),
                eval.role().getName(),
                eval.role().getDescription(),
                eval.measuredMatch(),
                eval.assessmentCoverage(),
                eval.evidenceStatus(),
                eval.measuredSkillCount(),
                eval.requiredSkillCount(),
                eval.requirementMetCount(),
                eval.needsImprovementCount(),
                eval.unassessedCount(),
                eval.skills()
        );
    }

    /**
     * Evaluates a role against pre-resolved competencies without additional DB queries.
     */
    public RoleEvaluationResult evaluateRole(CareerRole role,
                                             List<RoleSkill> roleSkills,
                                             Map<UUID, ResolvedSkillCompetency> latestBySkill) {
        validateCatalogue(role, roleSkills);

        BigDecimal totalWeight = BigDecimal.ZERO;
        BigDecimal measuredWeight = BigDecimal.ZERO;
        BigDecimal weightedContributionSum = BigDecimal.ZERO;

        List<SkillGapItemResponse> needsImprovement = new ArrayList<>();
        List<SkillGapItemResponse> unknownItems = new ArrayList<>();
        List<SkillGapItemResponse> metItems = new ArrayList<>();

        for (RoleSkill rs : roleSkills) {
            Skill skill = rs.getSkill();
            BigDecimal weight = rs.getWeight();
            BigDecimal required = rs.getRequiredLevel();
            totalWeight = totalWeight.add(weight);

            ResolvedSkillCompetency comp = latestBySkill.get(skill.getId());
            if (comp != null && comp.status() == EvidenceStatus.MEASURED && comp.score() != null) {
                BigDecimal score = comp.score();
                BigDecimal ratio = score.divide(required, INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
                BigDecimal achievement = ratio.compareTo(BigDecimal.ONE) > 0 ? BigDecimal.ONE : ratio;
                BigDecimal contribution = weight.multiply(achievement);

                measuredWeight = measuredWeight.add(weight);
                weightedContributionSum = weightedContributionSum.add(contribution);

                BigDecimal gap = required.subtract(score).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                BigDecimal priority = gap.compareTo(BigDecimal.ZERO) == 0
                        ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                        : weight.multiply(gap).divide(required, 2, RoundingMode.HALF_UP);

                SkillGapStatus status = gap.compareTo(BigDecimal.ZERO) == 0
                        ? SkillGapStatus.REQUIREMENT_MET
                        : SkillGapStatus.NEEDS_IMPROVEMENT;

                String note = status == SkillGapStatus.REQUIREMENT_MET
                        ? "Meets or exceeds the " + required.stripTrailingZeros().toPlainString() + "% target."
                        : "Practice " + skill.getName() + " to close the "
                        + gap.stripTrailingZeros().toPlainString() + "-point gap toward "
                        + required.stripTrailingZeros().toPlainString() + "%.";

                SkillGapItemResponse item = new SkillGapItemResponse(
                        skill.getId(),
                        skill.getName(),
                        skill.getCategory(),
                        required,
                        score,
                        weight,
                        status,
                        gap,
                        priority,
                        comp.sourceAttemptId(),
                        comp.assessedAt(),
                        note
                );

                if (status == SkillGapStatus.REQUIREMENT_MET) {
                    metItems.add(item);
                } else {
                    needsImprovement.add(item);
                }
            } else {
                SkillGapItemResponse unknownItem = new SkillGapItemResponse(
                        skill.getId(),
                        skill.getName(),
                        skill.getCategory(),
                        required,
                        null,
                        weight,
                        SkillGapStatus.UNKNOWN,
                        null,
                        null,
                        null,
                        null,
                        "Unassessed skill — complete an assessment covering " + skill.getName()
                                + " before prioritizing learning."
                );
                unknownItems.add(unknownItem);
            }
        }

        // Sort measured improvement areas by priority DESC, weight DESC, skillId ASC
        Comparator<SkillGapItemResponse> improvementComparator = Comparator
                .comparing(SkillGapItemResponse::priority, Comparator.reverseOrder())
                .thenComparing(SkillGapItemResponse::weight, Comparator.reverseOrder())
                .thenComparing(SkillGapItemResponse::skillId);
        needsImprovement.sort(improvementComparator);

        Comparator<SkillGapItemResponse> weightOrder = Comparator
                .comparing(SkillGapItemResponse::weight, Comparator.reverseOrder())
                .thenComparing(SkillGapItemResponse::skillId);
        unknownItems.sort(weightOrder);
        metItems.sort(weightOrder);

        List<SkillGapItemResponse> orderedAll = new ArrayList<>(roleSkills.size());
        orderedAll.addAll(needsImprovement);
        orderedAll.addAll(unknownItems);
        orderedAll.addAll(metItems);

        BigDecimal assessmentCoverage = measuredWeight.multiply(HUNDRED)
                .divide(totalWeight, 2, RoundingMode.HALF_UP);

        boolean hasMeasured = measuredWeight.compareTo(BigDecimal.ZERO) > 0;
        boolean eligibleForRanking = hasMeasured && assessmentCoverage.compareTo(COVERAGE_THRESHOLD) >= 0;

        BigDecimal measuredMatch = hasMeasured
                ? weightedContributionSum.multiply(HUNDRED).divide(measuredWeight, 2, RoundingMode.HALF_UP)
                : null;
        BigDecimal coverageAdjustedScore = hasMeasured
                ? weightedContributionSum.multiply(HUNDRED).divide(totalWeight, 2, RoundingMode.HALF_UP)
                : null;

        RoleEvidenceStatus evidenceStatus = eligibleForRanking
                ? RoleEvidenceStatus.SUFFICIENT_EVIDENCE
                : RoleEvidenceStatus.INSUFFICIENT_EVIDENCE;

        int measuredCount = metItems.size() + needsImprovement.size();

        return new RoleEvaluationResult(
                role,
                measuredMatch,
                assessmentCoverage,
                coverageAdjustedScore,
                eligibleForRanking,
                evidenceStatus,
                measuredCount,
                roleSkills.size(),
                metItems.size(),
                needsImprovement.size(),
                unknownItems.size(),
                metItems.stream().map(SkillGapItemResponse::skillName).toList(),
                needsImprovement.stream().map(SkillGapItemResponse::skillName).toList(),
                unknownItems.stream().map(SkillGapItemResponse::skillName).toList(),
                List.copyOf(orderedAll)
        );
    }

    private void validateCatalogue(CareerRole role, List<RoleSkill> roleSkills) {
        if (roleSkills == null || roleSkills.isEmpty()) {
            throw new IllegalStateException("Career role '" + role.getName() + "' has no configured skills");
        }
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (RoleSkill rs : roleSkills) {
            if (rs.getRequiredLevel() == null || rs.getRequiredLevel().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Invalid requiredLevel for role '" + role.getName() + "'");
            }
            if (rs.getWeight() == null || rs.getWeight().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Invalid weight for role '" + role.getName() + "'");
            }
            totalWeight = totalWeight.add(rs.getWeight());
        }
        if (totalWeight.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Total skill weight must be positive for role '" + role.getName() + "'");
        }
    }
}

