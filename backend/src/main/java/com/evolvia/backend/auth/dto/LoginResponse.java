package com.evolvia.backend.auth.dto;

/**
 * Response body for {@code POST /api/v1/auth/login} and {@code POST /api/v1/auth/refresh}.
 */
public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String email
) {}
