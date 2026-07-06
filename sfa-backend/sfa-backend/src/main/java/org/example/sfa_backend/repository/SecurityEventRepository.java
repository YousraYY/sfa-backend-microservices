package org.example.sfa_backend.repository;

import org.example.sfa_backend.entity.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SecurityEventRepository extends JpaRepository<SecurityEvent, String> {
    List<SecurityEvent> findByUsername(String username);
    List<SecurityEvent> findByEventType(String eventType);
    List<SecurityEvent> findBySeverity(String severity);
    List<SecurityEvent> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    long countByEventTypeAndCreatedAtAfter(String eventType, LocalDateTime after);
    List<SecurityEvent> findByCreatedAtAfterOrderByCreatedAtDesc(LocalDateTime after);
}