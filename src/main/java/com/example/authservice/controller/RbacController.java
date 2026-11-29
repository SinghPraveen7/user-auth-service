package com.example.authservice.controller;

import com.example.authservice.dto.RbacResponse;
import com.example.authservice.service.JwtRoleConverter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Demonstration endpoints verifying role-based access control for {@code USER} and {@code ADMIN}.
 */
@RestController
@RequestMapping("/api/v1/rbac")
public class RbacController {

    @GetMapping("/user")
    public RbacResponse userAccess(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        return new RbacResponse(
                "Access granted for USER or ADMIN role",
                jwt.getClaimAsString("preferred_username"),
                JwtRoleConverter.extractRoleNames(authentication)
        );
    }

    @GetMapping("/admin")
    public RbacResponse adminAccess(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        return new RbacResponse(
                "Access granted for ADMIN role",
                jwt.getClaimAsString("preferred_username"),
                JwtRoleConverter.extractRoleNames(authentication)
        );
    }
}
