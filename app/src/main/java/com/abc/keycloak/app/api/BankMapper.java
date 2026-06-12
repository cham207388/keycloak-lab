package com.abc.keycloak.app.api;

import com.abc.keycloak.app.api.dto.AccountResponse;
import com.abc.keycloak.app.api.dto.TransactionResponse;
import com.abc.keycloak.app.domain.Account;
import com.abc.keycloak.app.domain.TransactionEntry;

public final class BankMapper {

    private BankMapper() {
    }

    public static AccountResponse toAccountResponse(Account account) {
        return new AccountResponse(
                account.getAccountNumber(),
                account.getType(),
                account.getStatus(),
                account.getBalance(),
                account.getCurrency(),
                account.getCreatedAt());
    }

    public static TransactionResponse toTransactionResponse(TransactionEntry entry) {
        return new TransactionResponse(
                entry.getId(),
                entry.getType(),
                entry.getAmount(),
                entry.getBalanceAfter(),
                entry.getCounterparty(),
                entry.getReferenceId(),
                entry.getMemo(),
                entry.getCreatedAt());
    }
}
