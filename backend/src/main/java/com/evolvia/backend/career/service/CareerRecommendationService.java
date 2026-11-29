package com.evolvia.backend.career.service;

import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.service.CompetencyResolutionService;
import com.evolvia.backend.career.dto.CareerRecommendationItemResponse;
import com.evolvia.backend.career.dto.RecommendationsResponse;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.profile.entity.StudentProfile;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.skillgap.service.RoleEvaluationResult;
import com.evolvia.backend.skillgap.service.SkillGapService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Generates deterministic, explainable career recommendations from the student's
 * latest measured competencies and the database role-skill weight matrix.
 *
 * <p>Key design guarantees:
 * <ul>
 *   <li>Does not hardcode role requirements; reads {@code career_roles} and {@code role_skills}.</li>
 *   <li>Requires >= 60% assessment coverage for ranking eligibility (MVP heuristic).</li>
 *   <li>Ranks eligible roles by coverage-adjusted weighted achievement, then measuredMatch,
 *       then assessmentCoverage, then roleId.</li>
 *   <li>Displays interest alignment separately without altering technical scores.</li>
 *   <li>Does not claim predictive hiring validity.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CareerRecommendationService {

    private static final String RANKING_BASIS =
            "Roles meeting the 60% minimum assessment coverage heuristic are ranked by "
                    + "coverage-adjusted weighted achievement (measuredMatch * assessmentCoverage / 100), "
                    + "with ties broken by measuredMatch, assessmentCoverage, and role ID. "
                    + "Scores measure alignment with curated V1 role targets, not hiring probability.";

    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompetencyResolutionService competencyResolutionService;
    private final SkillGapService skillGapService;

    @Transactional(readOnly = true)
    public RecommendationsResponse getRecommendations(UUID userId) {
        List<CareerRole> roles = careerRoleRepository.findAllByOrderByNameAsc();
        Map<UUID, List<RoleSkill>> skillsByRole = roleSkillRepository
                .findAllByOrderByIdRoleIdAscWeightDescSkillIdAsc()
                .stream()
                .collect(Collectors.groupingBy(rs -> rs.getId().getRoleId()));

        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(userId);
        List<String> profileInterests = studentProfileRepository.findByUserId(userId)
                .map(StudentProfile::getInterests)
                .orElse(List.of());

        List<RoleEvaluationResult> evaluated = roles.stream()
                .map(role -> skillGapService.evaluateRole(
                        role,
                        skillsByRole.getOrDefault(role.getId(), List.of()),
                        latestBySkill
                ))
                .toList();

        // Partition into eligible (>= 60% coverage) vs insufficient evidence (< 60%)
        List<RoleEvaluationResult> eligible = evaluated.stream()
                .filter(RoleEvaluationResult::eligibleForRanking)
                .sorted(Comparator
                        .comparing(RoleEvaluationResult::coverageAdjustedScore, Comparator.reverseOrder())
                        .thenComparing(RoleEvaluationResult::measuredMatch, Comparator.reverseOrder())
                        .thenComparing(RoleEvaluationResult::assessmentCoverage, Comparator.reverseOrder())
                        .thenComparing(r -> r.role().getId()))
                .toList();

        List<RoleEvaluationResult> ineligible = evaluated.stream()
                .filter(r -> !r.eligibleForRanking())
                .sorted(Comparator
                        .comparing(RoleEvaluationResult::assessmentCoverage, Comparator.reverseOrder())
                        .thenComparing(r -> r.role().getId()))
                .toList();

        List<CareerRecommendationItemResponse> items = new ArrayList<>(evaluated.size());

        int rank = 1;
        for (RoleEvaluationResult eval : eligible) {
            items.add(toItem(eval, rank++, isInterestAligned(eval.role().getName(), profileInterests)));
        }
        for (RoleEvaluationResult eval : ineligible) {
            items.add(toItem(eval, null, isInterestAligned(eval.role().getName(), profileInterests)));
        }

        boolean hasAnyMeasured = !latestBySkill.isEmpty();

        return new RecommendationsResponse(
                SkillGapService.COVERAGE_THRESHOLD,
                RANKING_BASIS,
                hasAnyMeasured,
                List.copyOf(items)
        );
    }

    private CareerRecommendationItemResponse toItem(RoleEvaluationResult eval,
                                                    Integer rank,
                                                    boolean interestAligned) {
        return new CareerRecommendationItemResponse(
                eval.role().getId(),
                eval.role().getName(),
                eval.role().getDescription(),
                eval.measuredMatch(),
                eval.assessmentCoverage(),
                eval.coverageAdjustedScore(),
                eval.eligibleForRanking(),
                rank,
                eval.evidenceStatus(),
                eval.measuredSkillCount(),
                eval.requiredSkillCount(),
                interestAligned,
                eval.strengths(),
                eval.improvementAreas(),
                eval.unassessedSkills(),
                buildSummary(eval, rank)
        );
    }

    private String buildSummary(RoleEvaluationResult eval, Integer rank) {
        if (eval.measuredSkillCount() == 0) {
            return "Insufficient evidence: no required skills for " + eval.role().getName()
                    + " have been assessed yet. Take an assessment to generate a match score.";
        }
        if (!eval.eligibleForRanking()) {
            return "Insufficient evidence (" + formatPct(eval.assessmentCoverage())
                    + "% coverage, below the 60% ranking threshold). Assess "
                    + String.join(", ", eval.unassessedSkills())
                    + " to unlock a ranked comparison.";
        }
        if (eval.improvementAreas().isEmpty() && eval.unassessedSkills().isEmpty()) {
            return "Ranked #" + rank + " with " + formatPct(eval.measuredMatch())
                    + "% measured match across 100% of required skills — all target proficiencies met.";
        }
        if (eval.improvementAreas().isEmpty()) {
            return "Ranked #" + rank + " (" + formatPct(eval.measuredMatch())
                    + "% measured match, " + formatPct(eval.assessmentCoverage())
                    + "% coverage). All assessed skills meet targets; assess remaining: "
                    + String.join(", ", eval.unassessedSkills()) + ".";
        }
        return "Ranked #" + rank + " (" + formatPct(eval.measuredMatch())
                + "% measured match, " + formatPct(eval.assessmentCoverage())
                + "% coverage). Top improvement focus: " + eval.improvementAreas().getFirst() + ".";
    }

    private boolean isInterestAligned(String roleName, List<String> interests) {
        if (interests == null || interests.isEmpty()) {
            return false;
        }
        String normalizedRole = normalize(roleName);
        for (String interest : interests) {
            String normInterest = normalize(interest);
            if (normInterest.isEmpty()) continue;
            if (normalizedRole.equals(normInterest)
                    || normalizedRole.contains(normInterest)
                    || normInterest.contains(normalizedRole)) {
                return true;
            }
            if (normalizedRole.contains("ai") && (normInterest.contains("ai") || normInterest.contains("machine learning"))) {
                return true;
            }
            if (normalizedRole.contains("full stack") && (normInterest.contains("full stack") || normInterest.contains("backend") || normInterest.contains("frontend"))) {
                return true;
            }
            if (normalizedRole.contains("data analyst") && (normInterest.contains("data") || normInterest.contains("analytics"))) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private String formatPct(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }
}

