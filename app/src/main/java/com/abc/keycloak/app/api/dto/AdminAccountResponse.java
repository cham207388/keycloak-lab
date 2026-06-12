package com.abc.keycloak.app.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.abc.keycloak.app.domain.AccountStatus;
import com.abc.keycloak.app.domain.AccountType;

public record AdminAccountResponse(
        String accountNumber,
        String ownerUsername,
        AccountType type,
        AccountStatus status,
        BigDecimal balance,
        String currency,
        Instant createdAt) {
}
