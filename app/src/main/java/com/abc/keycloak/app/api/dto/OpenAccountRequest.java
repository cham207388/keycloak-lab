package com.abc.keycloak.app.api.dto;

import com.abc.keycloak.app.domain.AccountType;

import jakarta.validation.constraints.NotNull;

public record OpenAccountRequest(
        @NotNull AccountType type) {
}
