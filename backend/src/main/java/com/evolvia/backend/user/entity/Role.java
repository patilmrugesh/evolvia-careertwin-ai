package com.evolvia.backend.user.entity;

/**
 * Application user roles stored as strings in the database.
 * V0.2 public registration assigns STUDENT only; TPO and ADMIN
 * are reserved for future milestones.
 */
public enum Role {
    STUDENT,
    TPO,
    ADMIN
}

