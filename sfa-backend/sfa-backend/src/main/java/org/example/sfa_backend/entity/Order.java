package org.example.sfa_backend.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "client_id", nullable = false)
    private String clientId;

    @Column(name = "commercial_username", nullable = false)
    private String commercialUsername;

    @Column(nullable = false)
    private Double total;

    @Column(nullable = false)
    private String status; // PENDING, SYNCED, CONFIRMED, CANCELLED

    @Column(columnDefinition = "TEXT")
    private String items; // JSON string of ordered items

    private String notes;

    @Column(name = "sync_status")
    private String syncStatus; // PENDING_SYNC, SYNCED, CONFLICT

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "local_id")
    private String localId; // UUID from mobile app

    @Column(name = "client_version")
    private Long clientVersion; // timestamp from mobile

    @Column(name = "server_version")
    private Long serverVersion;


    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (syncStatus == null) {
            syncStatus = "PENDING_SYNC";
        }
        if (serverVersion == null) {
            serverVersion = System.currentTimeMillis();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Constructors
    public Order() {}

    public Order(String clientId, String commercialUsername, Double total,
                 String status, String items, String notes) {
        this.clientId = clientId;
        this.commercialUsername = commercialUsername;
        this.total = total;
        this.status = status;
        this.items = items;
        this.notes = notes;
        this.syncStatus = "PENDING_SYNC";
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getCommercialUsername() { return commercialUsername; }
    public void setCommercialUsername(String commercialUsername) { this.commercialUsername = commercialUsername; }

    public Double getTotal() { return total; }
    public void setTotal(Double total) { this.total = total; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getItems() { return items; }
    public void setItems(String items) { this.items = items; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getSyncStatus() { return syncStatus; }
    public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }

    public String getLocalId() { return localId; }
    public void setLocalId(String localId) { this.localId = localId; }

    public Long getClientVersion() { return clientVersion; }
    public void setClientVersion(Long clientVersion) { this.clientVersion = clientVersion; }

    public Long getServerVersion() { return serverVersion; }
    public void setServerVersion(Long serverVersion) { this.serverVersion = serverVersion; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
