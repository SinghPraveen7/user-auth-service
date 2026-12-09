package com.example.authservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withCreatedEntity;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withForbiddenRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.example.authservice.config.KeycloakProperties;
import com.example.authservice.dto.RegisterRequest;
import com.example.authservice.exception.AuthServiceException;
import java.net.URI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class KeycloakAdminClientTest {

    private static final String ADMIN_USERS_URI = "http://localhost:8180/admin/realms/auth-service/users";

    private MockRestServiceServer server;
    private KeycloakAdminClient client;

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
        client = new KeycloakAdminClient(builder.build(), properties, JsonMapper.builder().build());
    }

    @Test
    void createUserCreatesEnabledNonTemporaryUserWithoutRolesAndExtractsUserId() {
        server.expect(requestTo(ADMIN_USERS_URI))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sa-token"))
                .andExpect(content().string(containsString("\"enabled\":true")))
                .andExpect(content().string(containsString("\"temporary\":false")))
                .andExpect(content().string(not(containsString("realmRoles"))))
                .andRespond(withCreatedEntity(URI.create(ADMIN_USERS_URI + "/user-uuid-123")));

        String userId = client.createUser("sa-token", new RegisterRequest(
                "alice", "alice@example.com", "Alice", "Smith", "Password@123"
        ));

        assertThat(userId).isEqualTo("user-uuid-123");
        server.verify();
    }

    @Test
    void createUserMaps409ConflictTo409() {
        server.expect(requestTo(ADMIN_USERS_URI))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errorMessage\":\"User exists with same username\"}"));

        assertThatThrownBy(() -> client.createUser("sa-token", new RegisterRequest(
                "alice", "alice@example.com", "Alice", "Smith", "Password@123"
        )))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void createUserMaps400PolicyErrorTo400() {
        server.expect(requestTo(ADMIN_USERS_URI))
                .andRespond(withBadRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errorMessage\":\"Password policy not met\"}"));

        assertThatThrownBy(() -> client.createUser("sa-token", new RegisterRequest(
                "alice", "alice@example.com", "Alice", "Smith", "Password@123"
        )))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> {
                    AuthServiceException authEx = (AuthServiceException) ex;
                    assertThat(authEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(authEx.getMessage()).isEqualTo("Password policy not met");
                });
    }

    @Test
    void createUserMaps403ServiceAccountPermissionErrorTo502Not401() {
        server.expect(requestTo(ADMIN_USERS_URI))
                .andRespond(withForbiddenRequest());

        assertThatThrownBy(() -> client.createUser("sa-token", new RegisterRequest(
                "alice", "alice@example.com", "Alice", "Smith", "Password@123"
        )))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void resetPasswordSendsPutWithNonTemporaryCredentialAndMaps404ToNotFound() {
        String resetUri = ADMIN_USERS_URI + "/user-123/reset-password";
        server.expect(requestTo(resetUri))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sa-token"))
                .andExpect(content().string(containsString("\"type\":\"password\"")))
                .andExpect(content().string(containsString("\"temporary\":false")))
                .andRespond(withNoContent());

        client.resetPassword("sa-token", "user-123", "NewPass@123");
        server.verify();

        server.reset();
        server.expect(requestTo(resetUri))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.resetPassword("sa-token", "user-123", "NewPass@123"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void logoutUserPostsToAdminLogoutEndpointAndMaps403To502() {
        String logoutUri = ADMIN_USERS_URI + "/user-123/logout";
        server.expect(requestTo(logoutUri))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sa-token"))
                .andRespond(withNoContent());

        client.logoutUser("sa-token", "user-123");
        server.verify();

        server.reset();
        server.expect(requestTo(logoutUri))
                .andRespond(withForbiddenRequest());

        assertThatThrownBy(() -> client.logoutUser("sa-token", "user-123"))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
