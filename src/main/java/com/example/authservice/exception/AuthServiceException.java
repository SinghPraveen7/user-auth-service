package com.example.authservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Runtime exception carrying the HTTP status and client-safe message for auth and Keycloak errors.
 */
public class AuthServiceException extends RuntimeException {

    private final HttpStatus status;

    public AuthServiceException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public AuthServiceException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
