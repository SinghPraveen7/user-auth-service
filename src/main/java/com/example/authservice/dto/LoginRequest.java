package com.example.authservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for username/password login via Keycloak Direct Access Grants.
 */
public record LoginRequest(
        @NotBlank(message = "Username is required")
        String username,

        @NotBlank(message = "Password is required")
        String password
) {
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=[REDACTED]]";
    }
}
