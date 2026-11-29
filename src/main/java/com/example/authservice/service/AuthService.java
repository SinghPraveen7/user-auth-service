package com.example.authservice.service;

import com.example.authservice.dto.LoginRequest;
import com.example.authservice.dto.LogoutRequest;
import com.example.authservice.dto.RefreshTokenRequest;
import com.example.authservice.dto.RegisterRequest;
import com.example.authservice.dto.RegisterResponse;
import com.example.authservice.dto.TokenResponse;
import org.springframework.stereotype.Service;

/**
 * Coordinates user registration, login, token refresh, and logout with Keycloak.
 */
@Service
public class AuthService {

    private final KeycloakOidcClient oidcClient;
    private final KeycloakAdminClient adminClient;

    public AuthService(KeycloakOidcClient oidcClient, KeycloakAdminClient adminClient) {
        this.oidcClient = oidcClient;
        this.adminClient = adminClient;
    }

    public RegisterResponse register(RegisterRequest request) {
        String adminToken = oidcClient.issueAdminServiceAccountToken();
        String userId = adminClient.createUser(adminToken, request);
        return new RegisterResponse(
                userId,
                request.username(),
                request.email(),
                "User registered successfully"
        );
    }

    public TokenResponse login(LoginRequest request) {
        return oidcClient.issueTokensWithPassword(request.username(), request.password());
    }

    public TokenResponse refresh(RefreshTokenRequest request) {
        return oidcClient.refreshTokens(request.refreshToken());
    }

    public void logout(LogoutRequest request) {
        oidcClient.logout(request.refreshToken());
    }
}
