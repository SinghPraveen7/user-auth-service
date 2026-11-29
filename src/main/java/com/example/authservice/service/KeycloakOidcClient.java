package com.example.authservice.service;

import com.example.authservice.config.KeycloakProperties;
import com.example.authservice.dto.TokenResponse;
import com.example.authservice.exception.AuthServiceException;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

/**
 * Calls Keycloak OIDC token and logout endpoints using {@link RestClient}.
 */
@Component
public class KeycloakOidcClient {

    private static final Logger log = LoggerFactory.getLogger(KeycloakOidcClient.class);
    private static final String KC_ADMIN_API_SCOPE = "kc-admin-api";

    private final RestClient restClient;
    private final KeycloakProperties keycloakProperties;
    private final ObjectMapper objectMapper;

    public KeycloakOidcClient(
            RestClient keycloakRestClient,
            KeycloakProperties keycloakProperties,
            ObjectMapper objectMapper
    ) {
        this.restClient = keycloakRestClient;
        this.keycloakProperties = keycloakProperties;
        this.objectMapper = objectMapper;
    }

    public TokenResponse issueTokensWithPassword(String username, String password) {
        MultiValueMap<String, String> form = clientForm("password");
        form.add("username", username);
        form.add("password", password);
        return postTokenRequest(form, TokenFlow.USER_LOGIN);
    }

    public TokenResponse refreshTokens(String refreshToken) {
        MultiValueMap<String, String> form = clientForm("refresh_token");
        form.add("refresh_token", refreshToken);
        return postTokenRequest(form, TokenFlow.REFRESH);
    }

    public String issueAdminServiceAccountToken() {
        MultiValueMap<String, String> form = clientForm("client_credentials");
        form.add("scope", KC_ADMIN_API_SCOPE);
        TokenResponse response = postTokenRequest(form, TokenFlow.SERVICE_ACCOUNT);
        if (response.accessToken() == null || response.accessToken().isBlank()) {
            throw new AuthServiceException(
                    HttpStatus.BAD_GATEWAY,
                    "Identity provider did not return a service account access token"
            );
        }
        return response.accessToken();
    }

    public void logout(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", keycloakProperties.clientId());
        form.add("client_secret", keycloakProperties.clientSecret());
        form.add("refresh_token", refreshToken);

        try {
            restClient.post()
                    .uri(keycloakProperties.logoutUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw translateOidcException(ex, TokenFlow.LOGOUT);
        } catch (RestClientException ex) {
            log.error("Failed to reach Keycloak logout endpoint: {}", ex.getClass().getSimpleName());
            throw new AuthServiceException(HttpStatus.SERVICE_UNAVAILABLE, "Identity provider is unavailable");
        }
    }

    private MultiValueMap<String, String> clientForm(String grantType) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", grantType);
        form.add("client_id", keycloakProperties.clientId());
        form.add("client_secret", keycloakProperties.clientSecret());
        return form;
    }

    private TokenResponse postTokenRequest(MultiValueMap<String, String> form, TokenFlow flow) {
        try {
            KeycloakTokenPayload payload = restClient.post()
                    .uri(keycloakProperties.tokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(KeycloakTokenPayload.class);

            if (payload == null || payload.accessToken() == null || payload.accessToken().isBlank()) {
                throw new AuthServiceException(
                        HttpStatus.BAD_GATEWAY,
                        "Identity provider returned an empty token response"
                );
            }

            return new TokenResponse(
                    payload.accessToken(),
                    payload.refreshToken(),
                    payload.tokenType(),
                    payload.expiresIn(),
                    payload.refreshExpiresIn(),
                    payload.scope()
            );
        } catch (RestClientResponseException ex) {
            throw translateOidcException(ex, flow);
        } catch (RestClientException ex) {
            log.error("Failed to reach Keycloak token endpoint for flow {}: {}", flow, ex.getClass().getSimpleName());
            throw new AuthServiceException(HttpStatus.SERVICE_UNAVAILABLE, "Identity provider is unavailable");
        }
    }

    private AuthServiceException translateOidcException(RestClientResponseException ex, TokenFlow flow) {
        OidcErrorPayload errorPayload = parseError(ex.getResponseBodyAsString());
        String errorCode = errorPayload != null && errorPayload.error() != null
                ? errorPayload.error()
                : "";
        String description = errorPayload != null && errorPayload.errorDescription() != null
                ? errorPayload.errorDescription()
                : "";

        if (flow == TokenFlow.SERVICE_ACCOUNT) {
            log.error("Keycloak service-account token error: status={}, error={}",
                    ex.getStatusCode().value(), errorCode);
            return new AuthServiceException(
                    HttpStatus.BAD_GATEWAY,
                    "Authentication service configuration error"
            );
        }

        if (isClientConfigurationError(errorCode)) {
            log.error("Keycloak client configuration error during {}: status={}, error={}",
                    flow, ex.getStatusCode().value(), errorCode);
            return new AuthServiceException(
                    HttpStatus.BAD_GATEWAY,
                    "Authentication service configuration error"
            );
        }

        if ("invalid_grant".equals(errorCode) || "invalid_token".equals(errorCode)) {
            return switch (flow) {
                case USER_LOGIN -> mapUserLoginInvalidGrant(description);
                case REFRESH -> new AuthServiceException(
                        HttpStatus.UNAUTHORIZED,
                        "Refresh token is invalid or expired"
                );
                case LOGOUT -> new AuthServiceException(
                        HttpStatus.BAD_REQUEST,
                        "Refresh token is invalid or expired"
                );
                case SERVICE_ACCOUNT -> new AuthServiceException(
                        HttpStatus.BAD_GATEWAY,
                        "Authentication service configuration error"
                );
            };
        }

        if (flow == TokenFlow.LOGOUT && ex.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
            return new AuthServiceException(HttpStatus.BAD_REQUEST, "Refresh token is invalid or expired");
        }

        log.error("Unexpected Keycloak OIDC error during {}: status={}, error={}",
                flow, ex.getStatusCode().value(), errorCode);
        return new AuthServiceException(HttpStatus.BAD_GATEWAY, "Identity provider returned an error");
    }

    private AuthServiceException mapUserLoginInvalidGrant(String description) {
        String normalized = description.toLowerCase(Locale.ROOT);
        if (normalized.contains("disabled")) {
            return new AuthServiceException(HttpStatus.UNAUTHORIZED, "User account is disabled");
        }
        if (normalized.contains("not fully set up")) {
            return new AuthServiceException(
                    HttpStatus.BAD_GATEWAY,
                    "User account setup is incomplete in identity provider"
            );
        }
        return new AuthServiceException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    private boolean isClientConfigurationError(String errorCode) {
        return "invalid_client".equals(errorCode)
                || "unauthorized_client".equals(errorCode)
                || "unsupported_grant_type".equals(errorCode)
                || "invalid_scope".equals(errorCode);
    }

    private OidcErrorPayload parseError(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(body, OidcErrorPayload.class);
        } catch (Exception ignored) {
            return null;
        }
    }

    private enum TokenFlow {
        USER_LOGIN,
        REFRESH,
        LOGOUT,
        SERVICE_ACCOUNT
    }

    private record KeycloakTokenPayload(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("refresh_token") String refreshToken,
            @JsonProperty("token_type") String tokenType,
            @JsonProperty("expires_in") long expiresIn,
            @JsonProperty("refresh_expires_in") long refreshExpiresIn,
            @JsonProperty("scope") String scope
    ) {
    }

    private record OidcErrorPayload(
            @JsonProperty("error") String error,
            @JsonProperty("error_description") String errorDescription
    ) {
    }
}
