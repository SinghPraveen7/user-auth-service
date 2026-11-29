package com.example.authservice.dto;

import java.util.List;

/**
 * Authenticated user claims extracted from the validated Keycloak JWT.
 */
public record UserInfoResponse(
        String subject,
        String username,
        String email,
        String firstName,
        String lastName,
        List<String> roles
) {
}
