package com.evolvia.backend.auth.service;

import com.evolvia.backend.user.entity.Role;

import java.util.UUID;

/**
 * Immutable authenticated principal stored in Spring SecurityContext
 * after JWT verification. Derives user identity strictly from the
 * verified token rather than request parameters.
 */
public record AuthenticatedUser(
        UUID userId,
        String email,
        Role role
) {}

