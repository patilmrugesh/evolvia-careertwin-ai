package com.evolvia.backend.common.exception;

/**
 * Thrown when a requested resource does not exist (or belongs to another user).
 * Maps to HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {
    private final String code;

    public ResourceNotFoundException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

