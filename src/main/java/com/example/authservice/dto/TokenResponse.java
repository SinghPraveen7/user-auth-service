package com.example.authservice.dto;

/**
 * Token response returned from Keycloak on login or refresh.
 */
public record TokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        long refreshExpiresIn,
        String scope
) {
    @Override
    public String toString() {
        return "TokenResponse[accessToken=[REDACTED], refreshToken=[REDACTED]"
                + ", tokenType=" + tokenType
                + ", expiresIn=" + expiresIn
                + ", refreshExpiresIn=" + refreshExpiresIn
                + ", scope=" + scope + "]";
    }
}
