package com.abc.keycloak.app;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.abc.keycloak.app.repository.AccountRepository;
import com.abc.keycloak.app.repository.TransactionRepository;

@AutoConfigureMockMvc
class BankIntegrationTest extends AbstractIntegrationTest {

    private static final UUID ALICE_SUB = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BOB_SUB = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    private String aliceAccountNumber;
    private String bobAccountNumber;

    @BeforeEach
    void setUpAccounts() throws Exception {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        aliceAccountNumber = openAccount(aliceJwt(), "CHECKING");
        bobAccountNumber = openAccount(bobJwt(), "CHECKING");
        deposit(aliceJwt(), aliceAccountNumber, "500.00");
        deposit(bobJwt(), bobAccountNumber, "100.00");
    }

    @Nested
    class AccountOperations {

        @Test
        void depositAndWithdrawHappyPath() throws Exception {
            mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", aliceAccountNumber)
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 25.50}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(525.50));

            mockMvc.perform(post("/api/accounts/{accountNumber}/withdraw", aliceAccountNumber)
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 25.50}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(500.00));
        }

        @Test
        void withdrawWithInsufficientFundsReturns422() throws Exception {
            mockMvc.perform(post("/api/accounts/{accountNumber}/withdraw", aliceAccountNumber)
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 9999.99}
                                    """))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.title").value("Insufficient funds"));
        }

        @Test
        void listMyAccountsReturnsOnlyMine() throws Exception {
            mockMvc.perform(get("/api/accounts").with(aliceJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].accountNumber").value(aliceAccountNumber));
        }

        @Test
        void transactionHistoryIsRecorded() throws Exception {
            mockMvc.perform(get("/api/accounts/{accountNumber}/transactions", aliceAccountNumber)
                            .with(aliceJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].type").value("DEPOSIT"));
        }

        @Test
        void closeAccountRequiresZeroBalance() throws Exception {
            mockMvc.perform(delete("/api/accounts/{accountNumber}", aliceAccountNumber).with(aliceJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid account operation"));

            withdrawAll(aliceJwt(), aliceAccountNumber, "500.00");

            mockMvc.perform(delete("/api/accounts/{accountNumber}", aliceAccountNumber).with(aliceJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CLOSED"));

            mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", aliceAccountNumber)
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 1.00}
                                    """))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class Isolation {

        @Test
        void aliceCannotViewBobAccount() throws Exception {
            mockMvc.perform(get("/api/accounts/{accountNumber}", bobAccountNumber).with(aliceJwt()))
                    .andExpect(status().isNotFound());
        }

        @Test
        void aliceCannotDepositToBobAccount() throws Exception {
            mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", bobAccountNumber)
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 10.00}
                                    """))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class Transfers {

        @Test
        void transferByAccountNumberCreatesBothLedgerLegs() throws Exception {
            mockMvc.perform(post("/api/transfers")
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "fromAccountNumber": "%s",
                                      "recipient": "%s",
                                      "amount": 75.25,
                                      "memo": "lunch"
                                    }
                                    """.formatted(aliceAccountNumber, bobAccountNumber)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.amount").value(75.25))
                    .andExpect(jsonPath("$.toAccountNumber").value(bobAccountNumber));

            mockMvc.perform(get("/api/accounts/{accountNumber}/transactions", aliceAccountNumber)
                            .with(aliceJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[?(@.type=='TRANSFER_OUT')]").exists());

            mockMvc.perform(get("/api/accounts/{accountNumber}/transactions", bobAccountNumber)
                            .with(bobJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[?(@.type=='TRANSFER_IN')]").exists());
        }

        @Test
        void transferByUsernameResolvesRecipient() throws Exception {
            mockMvc.perform(post("/api/transfers")
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "fromAccountNumber": "%s",
                                      "recipient": "bob",
                                      "amount": 10.00
                                    }
                                    """.formatted(aliceAccountNumber)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.toAccountNumber").value(bobAccountNumber));
        }

        @Test
        void selfTransferIsRejected() throws Exception {
            mockMvc.perform(post("/api/transfers")
                            .with(aliceJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "fromAccountNumber": "%s",
                                      "recipient": "%s",
                                      "amount": 1.00
                                    }
                                    """.formatted(aliceAccountNumber, aliceAccountNumber)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class AdminOversight {

        @Test
        void adminCanListAllAccounts() throws Exception {
            mockMvc.perform(get("/api/admin/accounts").with(bobJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2));
        }

        @Test
        void regularUserCannotListAllAccounts() throws Exception {
            mockMvc.perform(get("/api/admin/accounts").with(aliceJwt()))
                    .andExpect(status().isForbidden());
        }
    }

    private String openAccount(RequestPostProcessor auth, String type) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/accounts")
                        .with(auth)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"type": "%s"}
                                """.formatted(type)))
                .andExpect(status().isCreated())
                .andReturn();
        return readJsonPath(result, "$.accountNumber");
    }

    private void deposit(RequestPostProcessor auth, String accountNumber, String amount) throws Exception {
        mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", accountNumber)
                        .with(auth)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": %s}
                                """.formatted(amount)))
                .andExpect(status().isOk());
    }

    private void withdrawAll(RequestPostProcessor auth, String accountNumber, String amount) throws Exception {
        mockMvc.perform(post("/api/accounts/{accountNumber}/withdraw", accountNumber)
                        .with(auth)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": %s}
                                """.formatted(amount)))
                .andExpect(status().isOk());
    }

    private RequestPostProcessor aliceJwt() {
        return keycloakJwt(ALICE_SUB, "alice", "alice@example.com", List.of("app-user"));
    }

    private RequestPostProcessor bobJwt() {
        return keycloakJwt(BOB_SUB, "bob", "bob@example.com", List.of("app-user", "app-admin"));
    }

    private RequestPostProcessor keycloakJwt(UUID subject, String username, String email, List<String> roles) {
        Jwt jwt = Jwt.withTokenValue("synthetic-token-" + username)
                .header("alg", "RS256")
                .subject(subject.toString())
                .claim("preferred_username", username)
                .claim("email", email)
                .claim("realm_access", Map.of("roles", roles))
                .build();
        return authentication(jwtAuthenticationConverter.convert(jwt));
    }

    private String readJsonPath(MvcResult result, String jsonPath) throws Exception {
        com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), jsonPath);
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), jsonPath);
    }
}
