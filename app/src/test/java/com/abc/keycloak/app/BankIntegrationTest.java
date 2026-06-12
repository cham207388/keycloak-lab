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

    private static final UUID EBRAHIM_SUB = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BAICHAM_SUB = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    private String ebrahimAccountNumber;
    private String baichamAccountNumber;

    @BeforeEach
    void setUpAccounts() throws Exception {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        ebrahimAccountNumber = openAccount(ebrahimJwt(), "CHECKING");
        baichamAccountNumber = openAccount(baichamJwt(), "CHECKING");
        deposit(ebrahimJwt(), ebrahimAccountNumber, "500.00");
        deposit(baichamJwt(), baichamAccountNumber, "100.00");
    }

    @Nested
    class AccountOperations {

        @Test
        void depositAndWithdrawHappyPath() throws Exception {
            mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", ebrahimAccountNumber)
                            .with(ebrahimJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 25.50}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(525.50));

            mockMvc.perform(post("/api/accounts/{accountNumber}/withdraw", ebrahimAccountNumber)
                            .with(ebrahimJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 25.50}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(500.00));
        }

        @Test
        void withdrawWithInsufficientFundsReturns422() throws Exception {
            mockMvc.perform(post("/api/accounts/{accountNumber}/withdraw", ebrahimAccountNumber)
                            .with(ebrahimJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"amount": 9999.99}
                                    """))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.title").value("Insufficient funds"));
        }

        @Test
        void listMyAccountsReturnsOnlyMine() throws Exception {
            mockMvc.perform(get("/api/accounts").with(ebrahimJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].accountNumber").value(ebrahimAccountNumber));
        }

        @Test
        void transactionHistoryIsRecorded() throws Exception {
            mockMvc.perform(get("/api/accounts/{accountNumber}/transactions", ebrahimAccountNumber)
                            .with(ebrahimJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].type").value("DEPOSIT"));
        }

        @Test
        void closeAccountRequiresZeroBalance() throws Exception {
            mockMvc.perform(delete("/api/accounts/{accountNumber}", ebrahimAccountNumber).with(ebrahimJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid account operation"));

            withdrawAll(ebrahimJwt(), ebrahimAccountNumber, "500.00");

            mockMvc.perform(delete("/api/accounts/{accountNumber}", ebrahimAccountNumber).with(ebrahimJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CLOSED"));

            mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", ebrahimAccountNumber)
                            .with(ebrahimJwt())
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
        void ebrahimCannotViewBaichamAccount() throws Exception {
            mockMvc.perform(get("/api/accounts/{accountNumber}", baichamAccountNumber).with(ebrahimJwt()))
                    .andExpect(status().isNotFound());
        }

        @Test
        void ebrahimCannotDepositToBaichamAccount() throws Exception {
            mockMvc.perform(post("/api/accounts/{accountNumber}/deposit", baichamAccountNumber)
                            .with(ebrahimJwt())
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
                            .with(ebrahimJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "fromAccountNumber": "%s",
                                      "recipient": "%s",
                                      "amount": 75.25,
                                      "memo": "lunch"
                                    }
                                    """.formatted(ebrahimAccountNumber, baichamAccountNumber)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.amount").value(75.25))
                    .andExpect(jsonPath("$.toAccountNumber").value(baichamAccountNumber));

            mockMvc.perform(get("/api/accounts/{accountNumber}/transactions", ebrahimAccountNumber)
                            .with(ebrahimJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[?(@.type=='TRANSFER_OUT')]").exists());

            mockMvc.perform(get("/api/accounts/{accountNumber}/transactions", baichamAccountNumber)
                            .with(baichamJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[?(@.type=='TRANSFER_IN')]").exists());
        }

        @Test
        void transferByUsernameResolvesRecipient() throws Exception {
            mockMvc.perform(post("/api/transfers")
                            .with(ebrahimJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "fromAccountNumber": "%s",
                                      "recipient": "baicham",
                                      "amount": 10.00
                                    }
                                    """.formatted(ebrahimAccountNumber)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.toAccountNumber").value(baichamAccountNumber));
        }

        @Test
        void selfTransferIsRejected() throws Exception {
            mockMvc.perform(post("/api/transfers")
                            .with(ebrahimJwt())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "fromAccountNumber": "%s",
                                      "recipient": "%s",
                                      "amount": 1.00
                                    }
                                    """.formatted(ebrahimAccountNumber, ebrahimAccountNumber)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class AdminOversight {

        @Test
        void adminCanListAllAccounts() throws Exception {
            mockMvc.perform(get("/api/admin/accounts").with(baichamJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2));
        }

        @Test
        void regularUserCannotListAllAccounts() throws Exception {
            mockMvc.perform(get("/api/admin/accounts").with(ebrahimJwt()))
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

    private RequestPostProcessor ebrahimJwt() {
        return keycloakJwt(EBRAHIM_SUB, "ebrahim", "ebrahim@example.com", List.of("app-user"));
    }

    private RequestPostProcessor baichamJwt() {
        return keycloakJwt(BAICHAM_SUB, "baicham", "baicham@example.com", List.of("app-user", "app-admin"));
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
