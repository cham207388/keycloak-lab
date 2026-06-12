package com.abc.keycloak.app.api;

import org.springframework.security.oauth2.jwt.Jwt;

public final class JwtSupport {

    private JwtSupport() {
    }

    public static String subject(Jwt jwt) {
        return jwt.getSubject();
    }

    public static String username(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("JWT missing preferred_username claim");
        }
        return username.toLowerCase();
    }
}
