package com.example.authservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for revoking a Keycloak session via refresh token without requiring an access token.
 */
public record LogoutRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
) {
    @Override
    public String toString() {
        return "LogoutRequest[refreshToken=[REDACTED]]";
    }
}
