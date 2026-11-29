package com.evolvia.backend.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.util.Map;

/**
 * Standard API error response body used across all error scenarios.
 *
 * <p>Contract defined in docs/API.md:
 * <pre>
 * {
 *   "status": 400,
 *   "code": "VALIDATION_ERROR",
 *   "message": "Invalid input",
 *   "fieldErrors": { "email": "Invalid email" }
 * }
 * </pre>
 *
 * <p>{@code fieldErrors} is optional and only present on validation failures,
 * hence {@link JsonInclude#NON_NULL}.
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        int status,
        String code,
        String message,
        Map<String, String> fieldErrors
) {}

