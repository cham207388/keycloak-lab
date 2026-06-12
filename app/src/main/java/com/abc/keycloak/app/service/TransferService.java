package com.abc.keycloak.app.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.abc.keycloak.app.api.dto.TransferRequest;
import com.abc.keycloak.app.api.dto.TransferResponse;
import com.abc.keycloak.app.domain.Account;
import com.abc.keycloak.app.domain.AccountStatus;
import com.abc.keycloak.app.domain.TransactionEntry;
import com.abc.keycloak.app.domain.TransactionType;
import com.abc.keycloak.app.repository.AccountRepository;
import com.abc.keycloak.app.repository.TransactionRepository;
import com.abc.keycloak.app.service.exception.AccountNotFoundException;
import com.abc.keycloak.app.service.exception.InsufficientFundsException;
import com.abc.keycloak.app.service.exception.InvalidAccountOperationException;
import com.abc.keycloak.app.service.exception.RecipientNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class TransferService {

    private final AccountService accountService;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public TransferResponse transfer(Jwt jwt, TransferRequest request) {
        BigDecimal amount = AccountService.normalizeAmount(request.amount());

        Account sourcePreview = accountService.requireOwnedAccount(jwt, request.fromAccountNumber());
        Account destinationPreview = resolveRecipientAccount(request.recipient());

        if (sourcePreview.getId().equals(destinationPreview.getId())) {
            throw new InvalidAccountOperationException("Cannot transfer to the same account");
        }
        if (!sourcePreview.getCurrency().equals(destinationPreview.getCurrency())) {
            throw new InvalidAccountOperationException("Currency mismatch between accounts");
        }

        List<Account> lockedAccounts = List.of(sourcePreview, destinationPreview).stream()
                .sorted(Comparator.comparing(Account::getId))
                .map(account -> accountService.lockAccountForUpdate(account.getId()))
                .toList();

        Account from = findById(lockedAccounts, sourcePreview.getId());
        Account to = findById(lockedAccounts, destinationPreview.getId());

        accountService.ensureActive(from);
        accountService.ensureActive(to);

        if (from.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(from.getAccountNumber());
        }

        UUID referenceId = UUID.randomUUID();
        String memo = request.memo();

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        accountRepository.save(from);
        accountRepository.save(to);

        transactionRepository.save(TransactionEntry.create(
                from,
                TransactionType.TRANSFER_OUT,
                amount,
                from.getBalance(),
                to.getAccountNumber(),
                referenceId,
                memo));
        transactionRepository.save(TransactionEntry.create(
                to,
                TransactionType.TRANSFER_IN,
                amount,
                to.getBalance(),
                from.getAccountNumber(),
                referenceId,
                memo));

        log.debug(
                "Transferred {} {} from {} to {} (ref={})",
                amount,
                from.getCurrency(),
                from.getAccountNumber(),
                to.getAccountNumber(),
                referenceId);

        return new TransferResponse(
                referenceId,
                from.getAccountNumber(),
                to.getAccountNumber(),
                amount,
                from.getCurrency(),
                Instant.now());
    }

    private Account resolveRecipientAccount(String recipient) {
        String trimmed = recipient.trim();
        if (trimmed.matches("\\d{10}")) {
            Account account = accountRepository.findByAccountNumber(trimmed)
                    .orElseThrow(() -> new RecipientNotFoundException(trimmed));
            accountService.ensureActive(account);
            return account;
        }

        List<Account> accounts = accountRepository.findActiveByOwnerUsernameOrderByCreatedAtAsc(
                trimmed.toLowerCase(), AccountStatus.ACTIVE);
        if (accounts.isEmpty()) {
            throw new RecipientNotFoundException(trimmed);
        }
        return accounts.getFirst();
    }

    private Account findById(List<Account> accounts, UUID id) {
        return accounts.stream()
                .filter(account -> account.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Locked account missing: " + id));
    }
}
