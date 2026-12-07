package com.evolvia.backend.competency.dto;

import java.util.List;

public record CompetencyDetailResponse(
        CompetencyProfileDto profile,
        List<CompetencyProfileDto> children,
        List<CompetencyEventDto> events
) {
}
