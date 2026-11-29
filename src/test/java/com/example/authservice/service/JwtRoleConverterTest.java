package com.example.authservice.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtRoleConverterTest {

    private final JwtRoleConverter converter = new JwtRoleConverter();

    @Test
    void convertsRealmRolesToSpringRoleAuthorities() {
        Jwt jwt = jwtWithClaims(Map.of(
                "sub", "user-1",
                "realm_access", Map.of("roles", List.of("USER", "ADMIN", "default-roles-auth-service"))
        ));

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN", "ROLE_default-roles-auth-service");
    }

    @Test
    void doesNotDoublePrefixRolesStartingWithRoleUnderscore() {
        Jwt jwt = jwtWithClaims(Map.of(
                "sub", "user-1",
                "realm_access", Map.of("roles", List.of("ROLE_USER"))
        ));

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    @Test
    void returnsEmptyWhenRealmAccessOrRolesMissing() {
        Jwt noRealmAccess = jwtWithClaims(Map.of("sub", "user-1"));
        Jwt emptyRoles = jwtWithClaims(Map.of("sub", "user-1", "realm_access", Map.of()));

        assertThat(converter.convert(noRealmAccess)).isEmpty();
        assertThat(converter.convert(emptyRoles)).isEmpty();
    }

    private Jwt jwtWithClaims(Map<String, Object> claims) {
        return new Jwt(
                "token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "RS256"),
                claims
        );
    }
}
