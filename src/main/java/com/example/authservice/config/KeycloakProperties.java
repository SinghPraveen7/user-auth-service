package com.example.authservice.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Configuration properties for connecting to the Keycloak realm and OIDC endpoints.
 */
@Validated
@ConfigurationProperties(prefix = "keycloak")
public record KeycloakProperties(
        @NotBlank String baseUrl,
        @NotBlank String realm,
        @NotBlank String clientId,
        @NotBlank String clientSecret,
        @NotBlank String audience
) {

    public String normalizedBaseUrl() {
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String tokenUri() {
        return normalizedBaseUrl() + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    public String logoutUri() {
        return normalizedBaseUrl() + "/realms/" + realm + "/protocol/openid-connect/logout";
    }

    public String adminUsersUri() {
        return normalizedBaseUrl() + "/admin/realms/" + realm + "/users";
    }

    public String adminUserResetPasswordUri(String userId) {
        return UriComponentsBuilder.fromUriString(adminUsersUri())
                .pathSegment(userId, "reset-password")
                .toUriString();
    }

    public String adminUserLogoutUri(String userId) {
        return UriComponentsBuilder.fromUriString(adminUsersUri())
                .pathSegment(userId, "logout")
                .toUriString();
    }

    @Override
    public String toString() {
        return "KeycloakProperties[baseUrl=" + baseUrl
                + ", realm=" + realm
                + ", clientId=" + clientId
                + ", clientSecret=[REDACTED]"
                + ", audience=" + audience + "]";
    }
}
