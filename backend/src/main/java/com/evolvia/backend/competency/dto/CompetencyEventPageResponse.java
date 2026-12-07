package com.evolvia.backend.competency.dto;

import java.util.List;

public record CompetencyEventPageResponse(
        List<CompetencyEventDto> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
