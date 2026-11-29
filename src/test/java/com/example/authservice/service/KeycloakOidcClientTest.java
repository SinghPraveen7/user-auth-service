package com.example.authservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.example.authservice.config.KeycloakProperties;
import com.example.authservice.dto.TokenResponse;
import com.example.authservice.exception.AuthServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class KeycloakOidcClientTest {

    private static final String TOKEN_URI = "http://localhost:8180/realms/auth-service/protocol/openid-connect/token";
    private static final String LOGOUT_URI = "http://localhost:8180/realms/auth-service/protocol/openid-connect/logout";

    private MockRestServiceServer server;
    private KeycloakOidcClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        KeycloakProperties properties = new KeycloakProperties(
                "http://localhost:8180",
                "auth-service",
                "auth-service-client",
                "test-secret",
                "auth-service-api"
        );
        client = new KeycloakOidcClient(builder.build(), properties, JsonMapper.builder().build());
    }

    @Test
    void issueTokensWithPasswordReturnsMappedTokens() {
        server.expect(requestTo(TOKEN_URI))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().string(containsString("grant_type=password")))
                .andExpect(content().string(containsString("username=alice")))
                .andRespond(withSuccess("""
                        {
                          "access_token": "acc-123",
                          "refresh_token": "ref-456",
                          "token_type": "Bearer",
                          "expires_in": 300,
                          "refresh_expires_in": 1800,
                          "scope": "email profile"
                        }
                        """, MediaType.APPLICATION_JSON));

        TokenResponse response = client.issueTokensWithPassword("alice", "Secret@123");

        assertThat(response.accessToken()).isEqualTo("acc-123");
        assertThat(response.refreshToken()).isEqualTo("ref-456");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(300L);
        server.verify();
    }

    @Test
    void issueTokensWithPasswordMapsBadUserCredentialsTo401() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withUnauthorizedRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":"invalid_grant","error_description":"Invalid user credentials"}
                                """));

        assertThatThrownBy(() -> client.issueTokensWithPassword("alice", "wrong"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> {
                    AuthServiceException authEx = (AuthServiceException) ex;
                    assertThat(authEx.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(authEx.getMessage()).isEqualTo("Invalid username or password");
                });
    }

    @Test
    void issueTokensWithPasswordDoesNotReportInvalidClientAsBadUserCredentials() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withUnauthorizedRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":"invalid_client","error_description":"Invalid client or Invalid client credentials"}
                                """));

        assertThatThrownBy(() -> client.issueTokensWithPassword("alice", "Secret@123"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> {
                    AuthServiceException authEx = (AuthServiceException) ex;
                    assertThat(authEx.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(authEx.getMessage()).isEqualTo("Authentication service configuration error");
                });
    }

    @Test
    void issueTokensWithPasswordDoesNotReportUnauthorizedClientAsBadUserCredentials() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withBadRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":"unauthorized_client","error_description":"Client not allowed for direct access grants"}
                                """));

        assertThatThrownBy(() -> client.issueTokensWithPassword("alice", "Secret@123"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> {
                    AuthServiceException authEx = (AuthServiceException) ex;
                    assertThat(authEx.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(authEx.getMessage()).isEqualTo("Authentication service configuration error");
                });
    }

    @Test
    void issueAdminServiceAccountTokenSendsKcAdminApiScopeAndMapsConfigErrorsTo502() {
        server.expect(requestTo(TOKEN_URI))
                .andExpect(content().string(containsString("grant_type=client_credentials")))
                .andExpect(content().string(containsString("scope=kc-admin-api")))
                .andRespond(withUnauthorizedRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":"invalid_client","error_description":"Invalid client credentials"}
                                """));

        assertThatThrownBy(() -> client.issueAdminServiceAccountToken())
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> {
                    AuthServiceException authEx = (AuthServiceException) ex;
                    assertThat(authEx.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(authEx.getMessage()).isEqualTo("Authentication service configuration error");
                });
        server.verify();
    }

    @Test
    void refreshTokensMapsInvalidGrantTo401() {
        server.expect(requestTo(TOKEN_URI))
                .andExpect(content().string(containsString("grant_type=refresh_token")))
                .andRespond(withBadRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":"invalid_grant","error_description":"Session not active"}
                                """));

        assertThatThrownBy(() -> client.refreshTokens("expired-refresh"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void logoutSucceedsOn204AndMapsKeycloakServerErrorTo502() {
        server.expect(requestTo(LOGOUT_URI))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("refresh_token=ref-1")))
                .andRespond(withNoContent());

        client.logout("ref-1");
        server.verify();

        server.reset();
        server.expect(requestTo(LOGOUT_URI))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.logout("ref-1"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
