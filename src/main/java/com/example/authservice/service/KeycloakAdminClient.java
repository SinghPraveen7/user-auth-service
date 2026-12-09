package com.example.authservice.service;

import com.example.authservice.config.KeycloakProperties;
import com.example.authservice.dto.RegisterRequest;
import com.example.authservice.exception.AuthServiceException;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URI;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

/**
 * Calls Keycloak's Admin REST API to provision new user accounts.
 */
@Component
public class KeycloakAdminClient {

    private static final Logger log = LoggerFactory.getLogger(KeycloakAdminClient.class);

    private final RestClient restClient;
    private final KeycloakProperties keycloakProperties;
    private final ObjectMapper objectMapper;

    public KeycloakAdminClient(
            RestClient keycloakRestClient,
            KeycloakProperties keycloakProperties,
            ObjectMapper objectMapper
    ) {
        this.restClient = keycloakRestClient;
        this.keycloakProperties = keycloakProperties;
        this.objectMapper = objectMapper;
    }

    public String createUser(String adminAccessToken, RegisterRequest request) {
        CreateUserPayload payload = new CreateUserPayload(
                request.username(),
                request.email(),
                request.firstName(),
                request.lastName(),
                true,
                List.of(new CredentialPayload("password", request.password(), false))
        );

        ResponseEntity<Void> response = executeAdminCall(
                () -> restClient.post()
                        .uri(keycloakProperties.adminUsersUri())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity(),
                "Authentication service is not authorized to register users",
                "Invalid user registration details"
        );
        return extractUserId(response.getHeaders().getLocation());
    }

    public void resetPassword(String adminAccessToken, String userId, String newPassword) {
        CredentialPayload payload = new CredentialPayload("password", newPassword, false);
        executeAdminCall(
                () -> restClient.put()
                        .uri(keycloakProperties.adminUserResetPasswordUri(userId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity(),
                "Authentication service is not authorized to update user passwords",
                "New password does not satisfy identity provider policy"
        );
    }

    public void logoutUser(String adminAccessToken, String userId) {
        executeAdminCall(
                () -> restClient.post()
                        .uri(keycloakProperties.adminUserLogoutUri(userId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .retrieve()
                        .toBodilessEntity(),
                "Authentication service is not authorized to log out users",
                "Unable to log out user session"
        );
    }

    private <T> T executeAdminCall(
            Supplier<T> call,
            String unauthorizedMessage,
            String badRequestFallback
    ) {
        try {
            return call.get();
        } catch (RestClientResponseException ex) {
            throw translateAdminException(ex, unauthorizedMessage, badRequestFallback);
        } catch (RestClientException ex) {
            log.error("Failed to reach Keycloak admin endpoint: {}", ex.getClass().getSimpleName());
            throw new AuthServiceException(HttpStatus.SERVICE_UNAVAILABLE, "Identity provider is unavailable");
        }
    }

    private AuthServiceException translateAdminException(
            RestClientResponseException ex,
            String unauthorizedMessage,
            String badRequestFallback
    ) {
        int statusCode = ex.getStatusCode().value();
        String errorMessage = parseErrorMessage(ex.getResponseBodyAsString());

        if (statusCode == HttpStatus.CONFLICT.value()) {
            return new AuthServiceException(
                    HttpStatus.CONFLICT,
                    "A user with this username or email already exists"
            );
        }

        if (statusCode == HttpStatus.NOT_FOUND.value()) {
            return new AuthServiceException(HttpStatus.NOT_FOUND, "User account not found");
        }

        if (statusCode == HttpStatus.BAD_REQUEST.value()) {
            String safeMessage = (errorMessage != null && !errorMessage.isBlank())
                    ? errorMessage
                    : badRequestFallback;
            return new AuthServiceException(HttpStatus.BAD_REQUEST, safeMessage);
        }

        if (statusCode == HttpStatus.UNAUTHORIZED.value() || statusCode == HttpStatus.FORBIDDEN.value()) {
            log.error("Keycloak admin API authorization failure: status={}", statusCode);
            return new AuthServiceException(HttpStatus.BAD_GATEWAY, unauthorizedMessage);
        }

        log.error("Unexpected Keycloak admin API error: status={}", statusCode);
        return new AuthServiceException(HttpStatus.BAD_GATEWAY, "Identity provider returned an error");
    }

    private String extractUserId(URI location) {
        if (location == null) {
            return null;
        }
        String path = location.getPath();
        if (path == null || path.isBlank()) {
            return null;
        }
        int lastSlash = path.lastIndexOf('/');
        return lastSlash >= 0 && lastSlash < path.length() - 1
                ? path.substring(lastSlash + 1)
                : null;
    }

    private String parseErrorMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            AdminErrorPayload payload = objectMapper.readValue(body, AdminErrorPayload.class);
            return payload != null ? payload.errorMessage() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private record CreateUserPayload(
            String username,
            String email,
            String firstName,
            String lastName,
            boolean enabled,
            List<CredentialPayload> credentials
    ) {
    }

    private record CredentialPayload(
            String type,
            String value,
            boolean temporary
    ) {
    }

    private record AdminErrorPayload(@JsonProperty("errorMessage") String errorMessage) {
    }
}
