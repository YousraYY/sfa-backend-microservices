package org.example.sfa_backend.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.sfa_backend.entity.SecurityEvent;
import org.example.sfa_backend.service.SecurityService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/security")
@Tag(name = "Sécurité", description = "Audit de sécurité et monitoring")
@SecurityRequirement(name = "Keycloak")
public class SecurityController {

    private final SecurityService securityService;

    public SecurityController(SecurityService securityService) {
        this.securityService = securityService;
    }

    // Manager only: View security summary
    @GetMapping("/summary")
    @PreAuthorize("hasRole('MANAGER')")
    public Map<String, Object> getSecuritySummary() {
        return securityService.getSecuritySummary();
    }

    // Manager only: View recent security events
    @GetMapping("/events")
    @PreAuthorize("hasRole('MANAGER')")
    public List<SecurityEvent> getRecentEvents(@RequestParam(defaultValue = "24") int hours) {
        return securityService.getRecentEvents(hours);
    }

    // Manager only: View events for a specific user
    @GetMapping("/events/user/{username}")
    @PreAuthorize("hasRole('MANAGER')")
    public List<SecurityEvent> getUserEvents(@PathVariable String username) {
        return securityService.getUserEvents(username);
    }

    // Manager only: View top offenders (users with most failures)
    @GetMapping("/top-offenders")
    @PreAuthorize("hasRole('MANAGER')")
    public Map<String, Long> getTopOffenders() {
        return securityService.getTopOffenders(10);
    }

    // Any authenticated user: View my own security events
    @GetMapping("/my-events")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public List<SecurityEvent> getMyEvents(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return securityService.getUserEvents(username);
    }

    // Log a login event (called after successful authentication)
    @PostMapping("/log-login")
    @PreAuthorize("hasAnyRole('COMMERCIAL', 'MANAGER')")
    public Map<String, String> logLogin(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        securityService.logEvent("LOGIN_SUCCESS", username, "mobile",
                "/api/auth/login", "Successful login", "LOW");
        return Map.of("status", "logged");
    }
}