package com.example.authservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for exchanging a refresh token for a new token pair.
 */
public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
) {
    @Override
    public String toString() {
        return "RefreshTokenRequest[refreshToken=[REDACTED]]";
    }
}
