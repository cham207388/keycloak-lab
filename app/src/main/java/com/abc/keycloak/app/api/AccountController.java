package com.abc.keycloak.app.api;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.abc.keycloak.app.api.dto.AccountResponse;
import com.abc.keycloak.app.api.dto.AmountRequest;
import com.abc.keycloak.app.api.dto.OpenAccountRequest;
import com.abc.keycloak.app.api.dto.TransactionResponse;
import com.abc.keycloak.app.service.AccountService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody OpenAccountRequest request) {
        AccountResponse response = accountService.openAccount(jwt, request.type());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{accountNumber}")
                .buildAndExpand(response.accountNumber())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public List<AccountResponse> listMyAccounts(@AuthenticationPrincipal Jwt jwt) {
        return accountService.listMyAccounts(jwt);
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse getMyAccount(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String accountNumber) {
        return accountService.getMyAccount(jwt, accountNumber);
    }

    @PostMapping("/{accountNumber}/deposit")
    public AccountResponse deposit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String accountNumber,
            @Valid @RequestBody AmountRequest request) {
        return accountService.deposit(jwt, accountNumber, request.amount());
    }

    @PostMapping("/{accountNumber}/withdraw")
    public AccountResponse withdraw(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String accountNumber,
            @Valid @RequestBody AmountRequest request) {
        return accountService.withdraw(jwt, accountNumber, request.amount());
    }

    @GetMapping("/{accountNumber}/transactions")
    public Page<TransactionResponse> listTransactions(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String accountNumber,
            @PageableDefault(size = 20) Pageable pageable) {
        return accountService.listTransactions(jwt, accountNumber, pageable);
    }

    @DeleteMapping("/{accountNumber}")
    public AccountResponse closeAccount(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String accountNumber) {
        return accountService.closeAccount(jwt, accountNumber);
    }
}
