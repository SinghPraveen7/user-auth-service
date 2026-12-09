package com.example.authservice.controller;

import com.example.authservice.dto.ChangePasswordRequest;
import com.example.authservice.dto.MessageResponse;
import com.example.authservice.dto.UserInfoResponse;
import com.example.authservice.service.AuthService;
import com.example.authservice.service.JwtRoleConverter;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated user endpoints for reading profile claims and changing the user's password.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public UserInfoResponse me(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        return new UserInfoResponse(
                jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"),
                JwtRoleConverter.extractRoleNames(authentication)
        );
    }

    @PostMapping("/me/password")
    public ResponseEntity<MessageResponse> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(
                jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"),
                request
        );
        return ResponseEntity.ok(new MessageResponse(
                "Password changed successfully. Active sessions have been logged out."
        ));
    }
}
