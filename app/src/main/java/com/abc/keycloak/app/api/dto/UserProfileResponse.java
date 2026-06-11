package com.abc.keycloak.app.api.dto;

import java.util.List;
import java.util.Map;

public record UserProfileResponse(
        String username,
        String email,
        List<String> roles,
        Map<String, Object> claims) {
}
