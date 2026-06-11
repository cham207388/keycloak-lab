package com.abc.keycloak.app.api;

import java.time.Instant;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.abc.keycloak.app.api.dto.DashboardResponse;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    /**
     * Double enforcement on purpose: the filter chain already restricts
     * /api/admin/** to app-admin, and @PreAuthorize demonstrates
     * method-level security on top.
     */
    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('app-admin')")
    public DashboardResponse dashboard(Authentication authentication) {
        return new DashboardResponse(
                "Admin dashboard - only app-admin can see this",
                authentication.getName(),
                Instant.now());
    }
}
