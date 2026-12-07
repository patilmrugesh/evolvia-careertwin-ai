package com.evolvia.backend.competency.dto;

import java.util.List;

public record CompetencyOverviewResponse(
        String algorithmVersion,
        int totalSkills,
        int measuredSkillsCount,
        int improvingCount,
        int decliningCount,
        boolean reconstructionPending,
        List<CompetencyProfileDto> skills,
        List<CompetencyEventDto> recentEvents
) {
}
