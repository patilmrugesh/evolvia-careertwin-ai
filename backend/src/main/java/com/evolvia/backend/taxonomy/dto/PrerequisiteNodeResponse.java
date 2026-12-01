package com.evolvia.backend.taxonomy.dto;

import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;

import java.util.UUID;

public record PrerequisiteNodeResponse(
        UUID id,
        ConceptType conceptType,
        String slug,
        String name,
        PrerequisiteStrength strength,
        String rationale
) {
}
