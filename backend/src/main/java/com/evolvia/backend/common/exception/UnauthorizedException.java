package com.evolvia.backend.common.exception;

/**
 * Thrown when authentication fails (e.g., bad email or password).
 * Maps to HTTP 401.
 */
public class UnauthorizedException extends RuntimeException {
    private final String code;

    public UnauthorizedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

