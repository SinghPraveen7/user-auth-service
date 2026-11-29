package com.example.authservice.dto;

/**
 * Response payload returned after successful user registration.
 */
public record RegisterResponse(
        String userId,
        String username,
        String email,
        String message
) {
}
