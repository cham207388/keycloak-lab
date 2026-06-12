package com.abc.keycloak.app.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.abc.keycloak.app.domain.TransactionType;

public record TransactionResponse(
        UUID id,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String counterparty,
        UUID referenceId,
        String memo,
        Instant createdAt) {
}
