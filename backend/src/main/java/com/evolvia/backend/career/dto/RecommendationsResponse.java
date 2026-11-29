package com.evolvia.backend.career.dto;

import java.math.BigDecimal;
import java.util.List;

public record RecommendationsResponse(
        BigDecimal minimumCoverageThreshold,
        String rankingBasis,
        boolean hasAnyMeasuredSkills,
        List<CareerRecommendationItemResponse> recommendations
) {}

