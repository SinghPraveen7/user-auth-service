package com.example.authservice.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.authservice.config.KeycloakProperties;
import com.example.authservice.config.SecurityConfig;
import com.example.authservice.dto.ChangePasswordRequest;
import com.example.authservice.exception.AuthServiceException;
import com.example.authservice.service.AudienceValidator;
import com.example.authservice.service.AuthService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {UserController.class, RbacController.class})
@Import({SecurityConfig.class, UserAndRbacSecurityTest.TestJwtConfig.class})
@EnableConfigurationProperties(KeycloakProperties.class)
class UserAndRbacSecurityTest {

    private static final String ISSUER = "http://localhost:8180/realms/auth-service";
    private static final KeyPair TRUSTED_KEYS = generateRsaKeyPair();
    private static final KeyPair UNTRUSTED_KEYS = generateRsaKeyPair();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void missingTokenReturns401JsonError() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/users/me"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void untrustedSignatureReturns401() throws Exception {
        String token = signJwt(UNTRUSTED_KEYS, ISSUER, List.of("auth-service-api"), List.of("USER"), 300);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void wrongIssuerReturns401() throws Exception {
        String token = signJwt(TRUSTED_KEYS, "http://evil.example/realms/other", List.of("auth-service-api"), List.of("USER"), 300);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        String token = signJwt(TRUSTED_KEYS, ISSUER, List.of("auth-service-api"), List.of("USER"), -120);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void wrongAudienceReturns401() throws Exception {
        String token = signJwt(TRUSTED_KEYS, ISSUER, List.of("account"), List.of("USER"), 300);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void userRoleCanAccessMeAndUserRbacButReceives403OnAdminRbac() throws Exception {
        String userToken = signJwt(TRUSTED_KEYS, ISSUER, List.of("auth-service-api"), List.of("USER"), 300);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("user-123"))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("USER")));

        mockMvc.perform(get("/api/v1/rbac/user")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));

        mockMvc.perform(get("/api/v1/rbac/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/v1/rbac/admin"))
                .andExpect(jsonPath("$.message").value("You do not have permission to access this resource"));
    }

    @Test
    void adminRoleCanAccessBothUserAndAdminRbacEndpoints() throws Exception {
        String adminToken = signJwt(
                TRUSTED_KEYS,
                ISSUER,
                List.of("auth-service-api"),
                List.of("ADMIN", "USER"),
                300
        );

        mockMvc.perform(get("/api/v1/rbac/user")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", containsInAnyOrder("ADMIN", "USER")));

        mockMvc.perform(get("/api/v1/rbac/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Access granted for ADMIN role"))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("ADMIN", "USER")));
    }

    @Test
    void changePasswordRequiresAuthenticationAndValidatesNewPassword() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "OldPass@123", "newPassword": "NewPass@123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String userToken = signJwt(TRUSTED_KEYS, ISSUER, List.of("auth-service-api"), List.of("USER"), 300);

        mockMvc.perform(post("/api/v1/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "OldPass@123", "newPassword": "weak"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());

        verifyNoInteractions(authService);
    }

    @Test
    void changePasswordReturns200WhenValidAnd401WhenCurrentPasswordRejected() throws Exception {
        String userToken = signJwt(TRUSTED_KEYS, ISSUER, List.of("auth-service-api"), List.of("USER"), 300);
        doNothing().when(authService).changePassword(eq("user-123"), eq("alice"), any(ChangePasswordRequest.class));

        mockMvc.perform(post("/api/v1/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "OldPass@123", "newPassword": "NewPass@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password changed successfully. Active sessions have been logged out."));

        verify(authService).changePassword(
                eq("user-123"),
                eq("alice"),
                eq(new ChangePasswordRequest("OldPass@123", "NewPass@123"))
        );

        doThrow(new AuthServiceException(HttpStatus.UNAUTHORIZED, "Invalid username or password"))
                .when(authService).changePassword(eq("user-123"), eq("alice"), any(ChangePasswordRequest.class));

        mockMvc.perform(post("/api/v1/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "WrongPass@1", "newPassword": "NewPass@123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    private static String signJwt(
            KeyPair keyPair,
            String issuer,
            List<String> audience,
            List<String> roles,
            long expiresInSeconds
    ) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-123")
                .issuer(issuer)
                .audience(audience)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(expiresInSeconds)))
                .claim("preferred_username", "alice")
                .claim("email", "alice@example.com")
                .claim("given_name", "Alice")
                .claim("family_name", "Smith")
                .claim("realm_access", Map.of("roles", roles))
                .build();

        SignedJWT signedJwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        signedJwt.sign(new RSASSASigner((RSAPrivateKey) keyPair.getPrivate()));
        return signedJwt.serialize();
    }

    private static KeyPair generateRsaKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @TestConfiguration
    static class TestJwtConfig {

        @Bean
        @Primary
        JwtDecoder testJwtDecoder(
                @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
                KeycloakProperties keycloakProperties
        ) {
            NimbusJwtDecoder decoder = NimbusJwtDecoder
                    .withPublicKey((RSAPublicKey) TRUSTED_KEYS.getPublic())
                    .build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(issuerUri),
                    new AudienceValidator(keycloakProperties.audience())
            ));
            return decoder;
        }
    }
}
