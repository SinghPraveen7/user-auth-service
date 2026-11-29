package com.example.authservice.dto;

import java.util.List;

/**
 * Response payload for role-protected demonstration endpoints.
 */
public record RbacResponse(
        String message,
        String username,
        List<String> roles
) {
}
