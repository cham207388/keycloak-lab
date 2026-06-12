package com.abc.keycloak.app.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.abc.keycloak.app.domain.TransactionEntry;

public interface TransactionRepository extends JpaRepository<TransactionEntry, UUID> {

    Page<TransactionEntry> findByAccountIdOrderByCreatedAtDesc(UUID accountId, Pageable pageable);
}
