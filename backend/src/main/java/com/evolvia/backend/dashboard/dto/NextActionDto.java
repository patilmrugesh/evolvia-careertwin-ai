package com.evolvia.backend.dashboard.dto;

public record NextActionDto(
        String actionType,
        String title,
        String description,
        String ctaLabel,
        String ctaHref
) {}

