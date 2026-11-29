package com.evolvia.backend.auth.dto;

import com.evolvia.backend.user.entity.Role;

import java.util.UUID;

/**
 * Response body for {@code POST /api/v1/auth/register}.
 * Password hash is never included.
 */
public record RegisterResponse(
        UUID id,
        String email,
        Role role
) {}

