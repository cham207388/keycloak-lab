package com.abc.keycloak.app.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
public class TransactionEntry {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransactionType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(length = 255)
    private String counterparty;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(length = 500)
    private String memo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static TransactionEntry create(
            Account account,
            TransactionType type,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String counterparty,
            UUID referenceId,
            String memo) {
        TransactionEntry entry = new TransactionEntry();
        entry.id = UUID.randomUUID();
        entry.account = account;
        entry.type = type;
        entry.amount = amount;
        entry.balanceAfter = balanceAfter;
        entry.counterparty = counterparty;
        entry.referenceId = referenceId;
        entry.memo = memo;
        entry.createdAt = Instant.now();
        return entry;
    }
}
