package com.abc.keycloak.app.service;

import java.util.List;
import java.util.Map;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import com.abc.keycloak.app.api.dto.UserProfileResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Deliberately thin service layer: demonstrates the Lombok bean pattern
 * (records for data, Lombok for beans) and gives method-level security a
 * natural home in larger codebases.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class UserProfileService {

    public UserProfileResponse buildProfile(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        log.debug("Building profile for user '{}' (sub={})", username, jwt.getSubject());
        return new UserProfileResponse(
                username,
                jwt.getClaimAsString("email"),
                extractRealmRoles(jwt),
                jwt.getClaims());
    }

    private List<String> extractRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream().map(Object::toString).toList();
    }
}
