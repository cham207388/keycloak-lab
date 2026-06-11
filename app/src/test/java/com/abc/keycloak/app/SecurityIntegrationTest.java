package com.abc.keycloak.app;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Full authorization matrix using synthetic in-process JWTs - no running
 * Keycloak needed.
 *
 * Tokens are shaped exactly like Keycloak's (roles nested under
 * realm_access.roles) and run through the application's real
 * JwtAuthenticationConverter, so both the role mapping and the
 * preferred_username principal name are covered.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    private RequestPostProcessor keycloakJwt(String username, String email, List<String> realmRoles) {
        Jwt jwt = Jwt.withTokenValue("synthetic-token")
                .header("alg", "RS256")
                .subject(UUID.randomUUID().toString())
                .claim("preferred_username", username)
                .claim("email", email)
                .claim("realm_access", Map.of("roles", realmRoles))
                .build();
        return authentication(jwtAuthenticationConverter.convert(jwt));
    }

    private RequestPostProcessor aliceJwt() {
        return keycloakJwt("alice", "alice@example.com", List.of("app-user"));
    }

    private RequestPostProcessor bobJwt() {
        return keycloakJwt("bob", "bob@example.com", List.of("app-user", "app-admin"));
    }

    @Nested
    class PublicEndpoints {

        @Test
        void publicInfoIsAccessibleWithoutToken() throws Exception {
            mockMvc.perform(get("/api/public/info"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.application").value("poc-api"));
        }

        @Test
        void actuatorHealthIsAccessibleWithoutToken() throws Exception {
            mockMvc.perform(get("/actuator/health"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    class UserEndpoints {

        @Test
        void meWithoutTokenReturns401() throws Exception {
            mockMvc.perform(get("/api/user/me"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void meWithUserRoleReturns200AndEchoesClaims() throws Exception {
            mockMvc.perform(get("/api/user/me").with(aliceJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("alice"))
                    .andExpect(jsonPath("$.email").value("alice@example.com"))
                    .andExpect(jsonPath("$.roles[0]").value("app-user"))
                    .andExpect(jsonPath("$.claims.preferred_username").value("alice"));
        }

        @Test
        void meWithAdminRoleReturns200() throws Exception {
            mockMvc.perform(get("/api/user/me").with(bobJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("bob"));
        }
    }

    @Nested
    class AdminEndpoints {

        @Test
        void dashboardWithoutTokenReturns401() throws Exception {
            mockMvc.perform(get("/api/admin/dashboard"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void dashboardWithOnlyUserRoleReturns403() throws Exception {
            mockMvc.perform(get("/api/admin/dashboard").with(aliceJwt()))
                    .andExpect(status().isForbidden());
        }

        @Test
        void dashboardWithAdminRoleReturns200() throws Exception {
            mockMvc.perform(get("/api/admin/dashboard").with(bobJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requestedBy").value("bob"));
        }
    }
}
