package com.evolvia.backend.diagnostic.dto;

import java.util.List;
import java.util.UUID;

public record ReassessmentRecommendationsResponse(
        String algorithmVersion,
        UUID roleId,
        String roleName,
        List<ReassessmentPlanResponse> recommendations
) {
}
