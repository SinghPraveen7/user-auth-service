package com.example.authservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.example.authservice.dto.ChangePasswordRequest;
import com.example.authservice.dto.TokenResponse;
import com.example.authservice.exception.AuthServiceException;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;

class AuthServiceTest {

    private final KeycloakOidcClient oidcClient = mock(KeycloakOidcClient.class);
    private final KeycloakAdminClient adminClient = mock(KeycloakAdminClient.class);
    private final AuthService authService = new AuthService(oidcClient, adminClient);

    @Test
    void changePasswordAuthenticatesUpdatesPasswordAndLogsOutUser() {
        when(oidcClient.issueTokensWithPassword("alice", "OldPass@123"))
                .thenReturn(new TokenResponse("acc", "ref", "Bearer", 300, 1800, "email profile"));
        when(oidcClient.issueAdminServiceAccountToken()).thenReturn("sa-token");

        authService.changePassword(
                "user-123",
                "alice",
                new ChangePasswordRequest("OldPass@123", "NewPass@123")
        );

        InOrder order = inOrder(oidcClient, adminClient);
        order.verify(oidcClient).issueTokensWithPassword("alice", "OldPass@123");
        order.verify(oidcClient).issueAdminServiceAccountToken();
        order.verify(adminClient).resetPassword("sa-token", "user-123", "NewPass@123");
        order.verify(adminClient).logoutUser("sa-token", "user-123");
        verifyNoMoreInteractions(oidcClient, adminClient);
    }

    @Test
    void changePasswordStopsWithoutUpdatingOrLoggingOutWhenCurrentPasswordFails() {
        when(oidcClient.issueTokensWithPassword("alice", "WrongPass@1"))
                .thenThrow(new AuthServiceException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        assertThatThrownBy(() -> authService.changePassword(
                "user-123",
                "alice",
                new ChangePasswordRequest("WrongPass@1", "NewPass@123")
        ))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(oidcClient).issueTokensWithPassword("alice", "WrongPass@1");
        verifyNoMoreInteractions(oidcClient);
        verifyNoInteractions(adminClient);
    }

    @Test
    void changePasswordRejectsSamePasswordWithoutCallingKeycloak() {
        assertThatThrownBy(() -> authService.changePassword(
                "user-123",
                "alice",
                new ChangePasswordRequest("SamePass@123", "SamePass@123")
        ))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        verifyNoInteractions(oidcClient, adminClient);
    }

    @Test
    void changePasswordRejectsMissingSubjectOrUsernameWithoutCallingKeycloak() {
        assertThatThrownBy(() -> authService.changePassword(
                "user-123",
                null,
                new ChangePasswordRequest("OldPass@123", "NewPass@123")
        ))
                .isInstanceOf(AuthServiceException.class)
                .satisfies(ex -> assertThat(((AuthServiceException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verifyNoInteractions(oidcClient, adminClient);
    }
}
