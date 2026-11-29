package com.example.authservice.controller;

import com.example.authservice.dto.UserInfoResponse;
import com.example.authservice.service.JwtRoleConverter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Returns claims for the currently authenticated user from the validated JWT.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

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
}
