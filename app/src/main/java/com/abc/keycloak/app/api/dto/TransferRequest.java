package com.abc.keycloak.app.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TransferRequest(
        @NotBlank String fromAccountNumber,
        @NotBlank String recipient,
        @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
        String memo) {
}
