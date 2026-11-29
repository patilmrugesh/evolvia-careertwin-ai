package com.evolvia.backend.dashboard.dto;

import com.evolvia.backend.assessment.dto.AssessmentHistoryItemResponse;
import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.career.dto.RecommendationsResponse;
import com.evolvia.backend.profile.dto.ProfileResponse;
import com.evolvia.backend.roadmap.dto.RoadmapDetailResponse;
import com.evolvia.backend.roadmap.dto.RoadmapItemResponse;
import com.evolvia.backend.skillgap.dto.SkillGapAnalysisResponse;

import java.util.List;

public record DashboardResponse(
        ProfileResponse profile,
        AssessmentHistoryItemResponse latestAssessment,
        List<ResolvedSkillCompetency> validatedCompetencies,
        RecommendationsResponse recommendations,
        SkillGapAnalysisResponse selectedCareerGoal,
        RoadmapDetailResponse activeRoadmap,
        RoadmapItemResponse currentLearningObjective,
        NextActionDto nextRecommendedAction
) {}

