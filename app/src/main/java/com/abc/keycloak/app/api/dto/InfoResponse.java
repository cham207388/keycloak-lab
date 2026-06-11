package com.abc.keycloak.app.api.dto;

import java.time.Instant;

public record InfoResponse(
        String application,
        String message,
        Instant timestamp) {
}
