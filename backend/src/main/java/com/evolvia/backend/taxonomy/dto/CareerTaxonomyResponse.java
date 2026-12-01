package com.evolvia.backend.taxonomy.dto;

import java.util.List;
import java.util.UUID;

public record CareerTaxonomyResponse(
        UUID roleId,
        String roleName,
        String description,
        List<CareerTaxonomySkillResponse> skills
) {
}
