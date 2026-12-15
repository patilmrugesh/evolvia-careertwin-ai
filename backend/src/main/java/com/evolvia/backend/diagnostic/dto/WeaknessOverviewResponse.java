package com.evolvia.backend.diagnostic.dto;

import java.util.List;
import java.util.UUID;

public record WeaknessOverviewResponse(
        String algorithmVersion,
        UUID roleId,
        String roleName,
        int demonstratedWeaknessCount,
        int insufficientEvidenceCount,
        int unassessedCount,
        int page,
        int size,
        long totalElements,
        List<WeaknessItemDto> weaknesses,
        List<WeaknessItemDto> diagnosticNeeds
) {
}
