package org.example.sfa_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.sfa_backend.service.SecurityService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final SecurityService securityService;
    private final Map<String, Integer> requestCounts = new ConcurrentHashMap<>();
    private final Map<String, Long> windowStart = new ConcurrentHashMap<>();
    private static final int MAX_REQUESTS = 60; // requests per minute
    private static final long WINDOW_MS = 60_000; // 1 minute

    public RateLimitFilter(SecurityService securityService) {
        this.securityService = securityService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Only rate-limit API endpoints
        if (!request.getRequestURI().startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = request.getRemoteAddr();
        long now = System.currentTimeMillis();

        // Reset window if expired
        windowStart.putIfAbsent(clientIp, now);
        if (now - windowStart.get(clientIp) > WINDOW_MS) {
            windowStart.put(clientIp, now);
            requestCounts.put(clientIp, 0);
        }

        requestCounts.putIfAbsent(clientIp, 0);
        int count = requestCounts.get(clientIp) + 1;
        requestCounts.put(clientIp, count);

        if (count > MAX_REQUESTS) {
            securityService.logEvent("RATE_LIMIT_HIT", "anonymous", clientIp,
                    request.getRequestURI(), "Exceeded " + MAX_REQUESTS + " requests/minute", "HIGH");
            response.setStatus(429);
            response.getWriter().write("{\"error\":\"Too many requests. Please slow down.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}