package com.abc.keycloak.app;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
@AutoConfigureMockMvc
class SecurityIntegrationTest extends AbstractIntegrationTest {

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

    private RequestPostProcessor ebrahimJwt() {
        return keycloakJwt("ebrahim", "ebrahim@example.com", List.of("app-user"));
    }

    private RequestPostProcessor baichamJwt() {
        return keycloakJwt("baicham", "baicham@example.com", List.of("app-user", "app-admin"));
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

        @Test
        void corsPreflightAllowsSpaOrigin() throws Exception {
            mockMvc.perform(options("/api/accounts")
                            .header("Origin", "http://localhost:5173")
                            .header("Access-Control-Request-Method", "GET"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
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
            mockMvc.perform(get("/api/user/me").with(ebrahimJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("ebrahim"))
                    .andExpect(jsonPath("$.email").value("ebrahim@example.com"))
                    .andExpect(jsonPath("$.roles[0]").value("app-user"))
                    .andExpect(jsonPath("$.claims.preferred_username").value("ebrahim"));
        }

        @Test
        void meWithAdminRoleReturns200() throws Exception {
            mockMvc.perform(get("/api/user/me").with(baichamJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("baicham"));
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
            mockMvc.perform(get("/api/admin/dashboard").with(ebrahimJwt()))
                    .andExpect(status().isForbidden());
        }

        @Test
        void dashboardWithAdminRoleReturns200() throws Exception {
            mockMvc.perform(get("/api/admin/dashboard").with(baichamJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requestedBy").value("baicham"));
        }
    }
}
