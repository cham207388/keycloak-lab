package com.abc.keycloak.app.api;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.abc.keycloak.app.api.dto.AdminAccountResponse;
import com.abc.keycloak.app.api.dto.DashboardResponse;
import com.abc.keycloak.app.repository.AccountRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AccountRepository accountRepository;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('app-admin')")
    public DashboardResponse dashboard(Authentication authentication) {
        return new DashboardResponse(
                "Admin dashboard - bank oversight for app-admin",
                authentication.getName(),
                Instant.now());
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasRole('app-admin')")
    public Page<AdminAccountResponse> listAllAccounts(@PageableDefault(size = 20) Pageable pageable) {
        return accountRepository.findAll(pageable)
                .map(account -> new AdminAccountResponse(
                        account.getAccountNumber(),
                        account.getOwnerUsername(),
                        account.getType(),
                        account.getStatus(),
                        account.getBalance(),
                        account.getCurrency(),
                        account.getCreatedAt()));
    }
}
