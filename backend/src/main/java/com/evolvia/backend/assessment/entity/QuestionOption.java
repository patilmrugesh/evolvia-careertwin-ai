package com.evolvia.backend.assessment.entity;

/**
 * Single selectable option inside a question's JSONB options array.
 * Never includes correctness metadata.
 */
public record QuestionOption(
        String id,
        String text
) {}

