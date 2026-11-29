package com.evolvia.backend.common.exception;

/**
 * Thrown when an action is forbidden (e.g., attempting to assign a
 * privileged role during public registration). Maps to HTTP 403.
 */
public class ForbiddenException extends RuntimeException {
    private final String code;

    public ForbiddenException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

