package com.abc.keycloak.app.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID referenceId,
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal amount,
        String currency,
        Instant transferredAt) {
}
