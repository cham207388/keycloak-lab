package com.abc.keycloak.app.api.dto;

import java.time.Instant;

public record DashboardResponse(
        String message,
        String requestedBy,
        Instant generatedAt) {
}
