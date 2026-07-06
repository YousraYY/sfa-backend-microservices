package org.example.sfa_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.sfa_backend.service.SecurityService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class SecurityEventFilter extends OncePerRequestFilter {

    private final SecurityService securityService;

    public SecurityEventFilter(SecurityService securityService) {
        this.securityService = securityService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            int status = response.getStatus();

            // Log access denied events
            if (status == 401 || status == 403) {
                String username = "anonymous";
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                    username = jwt.getClaimAsString("preferred_username");
                }

                securityService.logEvent(
                        "ACCESS_DENIED",
                        username,
                        request.getRemoteAddr(),
                        request.getRequestURI(),
                        "HTTP " + status + " - " + (status == 401 ? "Unauthorized" : "Forbidden"),
                        status == 403 ? "MEDIUM" : "LOW"
                );
            }
        }
    }
}