package com.abc.keycloak.app.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
public class Account {

    @Id
    private UUID id;

    @Column(name = "account_number", nullable = false, unique = true, length = 10)
    private String accountNumber;

    @Column(name = "owner_subject", nullable = false)
    private String ownerSubject;

    @Column(name = "owner_username", nullable = false)
    private String ownerUsername;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false, length = 3)
    private String currency;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static Account open(
            String accountNumber,
            String ownerSubject,
            String ownerUsername,
            AccountType type) {
        Account account = new Account();
        account.id = UUID.randomUUID();
        account.accountNumber = accountNumber;
        account.ownerSubject = ownerSubject;
        account.ownerUsername = ownerUsername.toLowerCase();
        account.type = type;
        account.status = AccountStatus.ACTIVE;
        account.balance = BigDecimal.ZERO.setScale(2);
        account.currency = "USD";
        account.createdAt = Instant.now();
        return account;
    }
}
