package org.example.sfa_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sync_status")
public class SyncStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "last_sync_timestamp", nullable = false)
    private LocalDateTime lastSyncTimestamp;

    @Column(name = "orders_synced")
    private Integer ordersSynced = 0;

    @Column(name = "visits_synced")
    private Integer visitsSynced = 0;

    @Column(name = "total_syncs")
    private Integer totalSyncs = 0;

    @Column(name = "last_sync_status")
    private String lastSyncStatus; // SUCCESS, PARTIAL, FAILED

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (lastSyncTimestamp == null) {
            lastSyncTimestamp = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Constructors
    public SyncStatus() {}

    public SyncStatus(String username) {
        this.username = username;
        this.lastSyncTimestamp = LocalDateTime.now();
        this.totalSyncs = 0;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public LocalDateTime getLastSyncTimestamp() { return lastSyncTimestamp; }
    public void setLastSyncTimestamp(LocalDateTime lastSyncTimestamp) { this.lastSyncTimestamp = lastSyncTimestamp; }

    public Integer getOrdersSynced() { return ordersSynced; }
    public void setOrdersSynced(Integer ordersSynced) { this.ordersSynced = ordersSynced; }

    public Integer getVisitsSynced() { return visitsSynced; }
    public void setVisitsSynced(Integer visitsSynced) { this.visitsSynced = visitsSynced; }

    public Integer getTotalSyncs() { return totalSyncs; }
    public void setTotalSyncs(Integer totalSyncs) { this.totalSyncs = totalSyncs; }

    public String getLastSyncStatus() { return lastSyncStatus; }
    public void setLastSyncStatus(String lastSyncStatus) { this.lastSyncStatus = lastSyncStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}