package com.abc.keycloak.app.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.abc.keycloak.app.domain.Account;
import com.abc.keycloak.app.domain.AccountStatus;

import jakarta.persistence.LockModeType;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    List<Account> findByOwnerSubjectOrderByCreatedAtAsc(String ownerSubject);

    Optional<Account> findByAccountNumber(String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountNumber = :accountNumber")
    Optional<Account> findByAccountNumberForUpdate(@Param("accountNumber") String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT a FROM Account a
            WHERE LOWER(a.ownerUsername) = LOWER(:ownerUsername)
              AND a.status = :status
            ORDER BY a.createdAt ASC
            """)
    List<Account> findActiveByOwnerUsernameOrderByCreatedAtAsc(
            @Param("ownerUsername") String ownerUsername,
            @Param("status") AccountStatus status);
}
