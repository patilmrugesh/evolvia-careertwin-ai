package com.evolvia.backend.taxonomy.entity;

/**
 * Dependency strength between a target concept and its prerequisite.
 * REQUIRED prerequisites represent strict foundational dependencies;
 * RECOMMENDED prerequisites are advisory sequence guidance.
 */
public enum PrerequisiteStrength {
    REQUIRED,
    RECOMMENDED
}
