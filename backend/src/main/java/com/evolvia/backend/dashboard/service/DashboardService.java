package com.evolvia.backend.dashboard.service;

import com.evolvia.backend.assessment.dto.AssessmentHistoryItemResponse;
import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.service.AssessmentService;
import com.evolvia.backend.assessment.service.CompetencyResolutionService;
import com.evolvia.backend.career.dto.CareerRecommendationItemResponse;
import com.evolvia.backend.career.dto.RecommendationsResponse;
import com.evolvia.backend.career.service.CareerRecommendationService;
import com.evolvia.backend.dashboard.dto.DashboardResponse;
import com.evolvia.backend.dashboard.dto.NextActionDto;
import com.evolvia.backend.profile.dto.ProfileResponse;
import com.evolvia.backend.profile.service.ProfileService;
import com.evolvia.backend.roadmap.dto.RoadmapDetailResponse;
import com.evolvia.backend.roadmap.dto.RoadmapItemResponse;
import com.evolvia.backend.roadmap.dto.RoadmapSummaryResponse;
import com.evolvia.backend.roadmap.entity.RoadmapItem;
import com.evolvia.backend.roadmap.service.RoadmapService;
import com.evolvia.backend.skillgap.dto.SkillGapAnalysisResponse;
import com.evolvia.backend.skillgap.service.SkillGapService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Aggregates student profile, latest assessment evidence, validated competencies,
 * career recommendations, selected career skill gaps, active roadmap, and next action.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProfileService profileService;
    private final AssessmentService assessmentService;
    private final CompetencyResolutionService competencyResolutionService;
    private final CareerRecommendationService careerRecommendationService;
    private final SkillGapService skillGapService;
    private final RoadmapService roadmapService;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID userId) {
        ProfileResponse profile = profileService.findMyProfileOptional(userId).orElse(null);

        List<AssessmentHistoryItemResponse> history = assessmentService.getHistory(userId);
        AssessmentHistoryItemResponse latestSubmitted = history.stream()
                .filter(a -> a.status() == AttemptStatus.SUBMITTED)
                .findFirst()
                .orElse(null);

        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(userId);
        List<ResolvedSkillCompetency> competencies = latestBySkill.values().stream()
                .sorted(Comparator.comparing(ResolvedSkillCompetency::skillName))
                .toList();

        RecommendationsResponse recommendations = careerRecommendationService.getRecommendations(userId);

        Optional<RoadmapSummaryResponse> activeSummary = roadmapService.getLatestActiveRoadmapSummary(userId, latestBySkill);
        RoadmapDetailResponse activeRoadmap = activeSummary
                .map(summary -> roadmapService.getRoadmap(userId, summary.id()))
                .orElse(null);

        UUID goalRoleId = null;
        if (activeRoadmap != null) {
            goalRoleId = activeRoadmap.roleId();
        } else if (recommendations.recommendations() != null && !recommendations.recommendations().isEmpty()) {
            goalRoleId = recommendations.recommendations().stream()
                    .filter(CareerRecommendationItemResponse::eligibleForRanking)
                    .findFirst()
                    .map(CareerRecommendationItemResponse::roleId)
                    .orElse(null);
        }

        SkillGapAnalysisResponse selectedCareerGoal = goalRoleId != null
                ? skillGapService.analyzeRoleSkillGaps(userId, goalRoleId)
                : null;

        RoadmapItemResponse currentObjective = null;
        if (activeRoadmap != null && activeRoadmap.items() != null) {
            currentObjective = activeRoadmap.items().stream()
                    .filter(item -> !RoadmapItem.isCompletedStatus(item.status()))
                    .findFirst()
                    .orElse(null);
        }

        NextActionDto nextAction = computeNextAction(profile, latestSubmitted, activeRoadmap, currentObjective);

        return new DashboardResponse(
                profile,
                latestSubmitted,
                competencies,
                recommendations,
                selectedCareerGoal,
                activeRoadmap,
                currentObjective,
                nextAction
        );
    }

    private NextActionDto computeNextAction(
            ProfileResponse profile,
            AssessmentHistoryItemResponse latestSubmitted,
            RoadmapDetailResponse activeRoadmap,
            RoadmapItemResponse currentObjective
    ) {
        if (profile == null) {
            return new NextActionDto(
                    "COMPLETE_PROFILE",
                    "Complete your student profile",
                    "Add your academic background, interests, and career goals to unlock assessments and personalized roadmaps.",
                    "Complete onboarding",
                    "/onboarding"
            );
        }
        if (latestSubmitted == null) {
            return new NextActionDto(
                    "TAKE_ASSESSMENT",
                    "Take your first skill assessment",
                    "Establish validated competency scores so Evolvia can compute your career matches and personalized roadmap.",
                    "Start assessment",
                    "/assessments"
            );
        }
        if (activeRoadmap == null) {
            return new NextActionDto(
                    "GENERATE_ROADMAP",
                    "Generate a personalized learning roadmap",
                    "Select your target career role and weekly study hours to build a prioritized learning plan.",
                    "Choose career target",
                    "/roadmap"
            );
        }
        if (activeRoadmap.outdatedEvidence()) {
            return new NextActionDto(
                    "REGENERATE_ROADMAP",
                    "Update roadmap with latest assessment results",
                    "New validated assessment scores were recorded after this roadmap was generated. Regenerate to adapt your tasks.",
                    "Review & regenerate",
                    "/roadmap/" + activeRoadmap.id()
            );
        }
        if (currentObjective != null) {
            return new NextActionDto(
                    "CONTINUE_LEARNING",
                    currentObjective.title(),
                    currentObjective.objective(),
                    "Open roadmap task",
                    "/roadmap/" + activeRoadmap.id()
            );
        }
        return new NextActionDto(
                "REASSESS_SKILLS",
                "Reassess your skills to verify growth",
                "All tasks in your current roadmap are marked complete. Take a fresh assessment to update your validated competencies.",
                "Take reassessment",
                "/assessments"
        );
    }
}

