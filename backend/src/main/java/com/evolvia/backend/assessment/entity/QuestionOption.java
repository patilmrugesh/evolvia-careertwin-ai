package com.evolvia.backend.assessment.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Single selectable option inside a question's JSONB options array.
 * Optional {@code misconceptionTag} is never serialized to active student attempts.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record QuestionOption(
        String id,
        String text,
        String misconceptionTag
) {
    public QuestionOption(String id, String text) {
        this(id, text, null);
    }
}

