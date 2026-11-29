package com.evolvia.backend.common.exception;

/**
 * Thrown when a request conflicts with existing server state
 * (e.g., duplicate email registration). Maps to HTTP 409.
 */
public class ConflictException extends RuntimeException {
    private final String code;

    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

