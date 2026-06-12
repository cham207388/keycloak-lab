package com.abc.keycloak.app.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.abc.keycloak.app.api.BankMapper;
import com.abc.keycloak.app.api.JwtSupport;
import com.abc.keycloak.app.api.dto.AccountResponse;
import com.abc.keycloak.app.api.dto.TransactionResponse;
import com.abc.keycloak.app.domain.Account;
import com.abc.keycloak.app.domain.AccountStatus;
import com.abc.keycloak.app.domain.AccountType;
import com.abc.keycloak.app.domain.TransactionEntry;
import com.abc.keycloak.app.domain.TransactionType;
import com.abc.keycloak.app.repository.AccountRepository;
import com.abc.keycloak.app.repository.TransactionRepository;
import com.abc.keycloak.app.service.exception.AccountNotFoundException;
import com.abc.keycloak.app.service.exception.InsufficientFundsException;
import com.abc.keycloak.app.service.exception.InvalidAccountOperationException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private static final int ACCOUNT_NUMBER_LENGTH = 10;
    private static final int MAX_ACCOUNT_NUMBER_RETRIES = 5;

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AccountResponse openAccount(Jwt jwt, AccountType type) {
        String ownerSubject = JwtSupport.subject(jwt);
        String ownerUsername = JwtSupport.username(jwt);

        for (int attempt = 0; attempt < MAX_ACCOUNT_NUMBER_RETRIES; attempt++) {
            String accountNumber = generateAccountNumber();
            Account account = Account.open(accountNumber, ownerSubject, ownerUsername, type);
            try {
                Account saved = accountRepository.save(account);
                log.debug("Opened account {} for user {}", saved.getAccountNumber(), ownerUsername);
                return BankMapper.toAccountResponse(saved);
            } catch (DataIntegrityViolationException ex) {
                log.warn("Account number collision on {}, retrying", accountNumber);
            }
        }
        throw new IllegalStateException("Unable to generate a unique account number");
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listMyAccounts(Jwt jwt) {
        return accountRepository.findByOwnerSubjectOrderByCreatedAtAsc(JwtSupport.subject(jwt)).stream()
                .map(BankMapper::toAccountResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getMyAccount(Jwt jwt, String accountNumber) {
        return BankMapper.toAccountResponse(requireOwnedAccount(jwt, accountNumber));
    }

    @Transactional
    public AccountResponse deposit(Jwt jwt, String accountNumber, BigDecimal amount) {
        Account account = requireOwnedActiveAccountForUpdate(jwt, accountNumber);
        BigDecimal normalizedAmount = normalizeAmount(amount);
        account.setBalance(account.getBalance().add(normalizedAmount));
        accountRepository.save(account);
        transactionRepository.save(TransactionEntry.create(
                account,
                TransactionType.DEPOSIT,
                normalizedAmount,
                account.getBalance(),
                null,
                null,
                null));
        return BankMapper.toAccountResponse(account);
    }

    @Transactional
    public AccountResponse withdraw(Jwt jwt, String accountNumber, BigDecimal amount) {
        Account account = requireOwnedActiveAccountForUpdate(jwt, accountNumber);
        BigDecimal normalizedAmount = normalizeAmount(amount);
        if (account.getBalance().compareTo(normalizedAmount) < 0) {
            throw new InsufficientFundsException(accountNumber);
        }
        account.setBalance(account.getBalance().subtract(normalizedAmount));
        accountRepository.save(account);
        transactionRepository.save(TransactionEntry.create(
                account,
                TransactionType.WITHDRAWAL,
                normalizedAmount,
                account.getBalance(),
                null,
                null,
                null));
        return BankMapper.toAccountResponse(account);
    }

    @Transactional
    public AccountResponse closeAccount(Jwt jwt, String accountNumber) {
        Account account = requireOwnedActiveAccountForUpdate(jwt, accountNumber);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new InvalidAccountOperationException(
                    "Account must have zero balance before closing: " + accountNumber);
        }
        account.setStatus(AccountStatus.CLOSED);
        accountRepository.save(account);
        return BankMapper.toAccountResponse(account);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> listTransactions(Jwt jwt, String accountNumber, Pageable pageable) {
        Account account = requireOwnedAccount(jwt, accountNumber);
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(account.getId(), pageable)
                .map(BankMapper::toTransactionResponse);
    }

    Account requireOwnedAccount(Jwt jwt, String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        if (!account.getOwnerSubject().equals(JwtSupport.subject(jwt))) {
            throw new AccountNotFoundException(accountNumber);
        }
        return account;
    }

    Account requireOwnedActiveAccountForUpdate(Jwt jwt, String accountNumber) {
        Account account = accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        if (!account.getOwnerSubject().equals(JwtSupport.subject(jwt))) {
            throw new AccountNotFoundException(accountNumber);
        }
        ensureActive(account);
        return account;
    }

    Account requireActiveAccountForUpdate(String accountNumber) {
        Account account = accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        ensureActive(account);
        return account;
    }

    Account lockAccountForUpdate(UUID accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new IllegalStateException("Account disappeared during transfer: " + accountId));
    }

    void ensureActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidAccountOperationException("Account is not active: " + account.getAccountNumber());
        }
    }

    static BigDecimal normalizeAmount(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.UNNECESSARY);
    }

    private String generateAccountNumber() {
        StringBuilder builder = new StringBuilder(ACCOUNT_NUMBER_LENGTH);
        for (int i = 0; i < ACCOUNT_NUMBER_LENGTH; i++) {
            builder.append(secureRandom.nextInt(10));
        }
        return builder.toString();
    }
}
