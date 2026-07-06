package org.example.sfa_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "security_events")
public class SecurityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String eventType; // LOGIN_SUCCESS, LOGIN_FAILURE, TOKEN_REFRESH, RATE_LIMIT_HIT, ACCESS_DENIED

    @Column(nullable = false)
    private String username;

    @Column
    private String ipAddress;

    @Column
    private String endpoint;

    @Column
    private String details;

    @Column
    private String severity; // LOW, MEDIUM, HIGH, CRITICAL

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Constructors
    public SecurityEvent() {}

    public SecurityEvent(String eventType, String username, String ipAddress,
                         String endpoint, String details, String severity) {
        this.eventType = eventType;
        this.username = username;
        this.ipAddress = ipAddress;
        this.endpoint = endpoint;
        this.details = details;
        this.severity = severity;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}