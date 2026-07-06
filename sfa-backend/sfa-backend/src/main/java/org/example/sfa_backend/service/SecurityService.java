package org.example.sfa_backend.service;

import org.example.sfa_backend.entity.SecurityEvent;
import org.example.sfa_backend.repository.SecurityEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.stream.Collectors;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class SecurityService {

    private final SecurityEventRepository securityEventRepository;

    public SecurityService(SecurityEventRepository securityEventRepository) {
        this.securityEventRepository = securityEventRepository;
    }

    public SecurityEvent logEvent(String eventType, String username, String ipAddress,
                                  String endpoint, String details, String severity) {
        SecurityEvent event = new SecurityEvent(eventType, username, ipAddress, endpoint, details, severity);
        return securityEventRepository.save(event);
    }

    public List<SecurityEvent> getRecentEvents(int hours) {
        LocalDateTime since = LocalDateTime.now().minusHours(hours);
        return securityEventRepository.findByCreatedAtAfterOrderByCreatedAtDesc(since)
                .stream()
                .filter(e -> !e.getEndpoint().equals("/favicon.ico"))
                .collect(Collectors.toList());
    }

    public List<SecurityEvent> getUserEvents(String username) {
        return securityEventRepository.findByUsername(username);
    }

    public Map<String, Object> getSecuritySummary() {
        LocalDateTime last24h = LocalDateTime.now().minusHours(24);

        long loginFailures = securityEventRepository
                .countByEventTypeAndCreatedAtAfter("LOGIN_FAILURE", last24h);
        long accessDenied = securityEventRepository
                .countByEventTypeAndCreatedAtAfter("ACCESS_DENIED", last24h);
        long rateLimitHits = securityEventRepository
                .countByEventTypeAndCreatedAtAfter("RATE_LIMIT_HIT", last24h);

        return Map.of(
                "period", "Last 24 hours",
                "login_failures", loginFailures,
                "access_denied", accessDenied,
                "rate_limit_hits", rateLimitHits,
                "total_incidents", loginFailures + accessDenied + rateLimitHits,
                "threat_level", (loginFailures > 20 || accessDenied > 10) ? "HIGH" :
                        (loginFailures > 5 || accessDenied > 3) ? "MEDIUM" : "LOW"
        );
    }

    public Map<String, Long> getTopOffenders(int limit) {
        LocalDateTime last24h = LocalDateTime.now().minusHours(24);
        List<SecurityEvent> events = securityEventRepository
                .findByCreatedAtAfterOrderByCreatedAtDesc(last24h);

        return events.stream()
                .filter(e -> "LOGIN_FAILURE".equals(e.getEventType()))
                .map(SecurityEvent::getUsername)
                .limit(limit)
                .collect(java.util.stream.Collectors.groupingBy(
                        u -> u,
                        java.util.stream.Collectors.counting()
                ));
    }
}