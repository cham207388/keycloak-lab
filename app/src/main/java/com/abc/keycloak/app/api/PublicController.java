package com.abc.keycloak.app.api;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.abc.keycloak.app.api.dto.InfoResponse;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    @GetMapping("/info")
    public InfoResponse info() {
        return new InfoResponse(
                "poc-api",
                "Keycloak-protected bank API - public endpoint, no authentication required",
                Instant.now());
    }
}
