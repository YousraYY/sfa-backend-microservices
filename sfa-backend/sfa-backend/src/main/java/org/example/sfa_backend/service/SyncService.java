package org.example.sfa_backend.service;

import org.example.sfa_backend.entity.*;
import org.example.sfa_backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class SyncService {

    private final OrderRepository orderRepository;
    private final VisitReportRepository visitReportRepository;
    private final ClientRepository clientRepository;
    private final SyncStatusRepository syncStatusRepository;

    public SyncService(OrderRepository orderRepository,
                       VisitReportRepository visitReportRepository,
                       ClientRepository clientRepository,
                       SyncStatusRepository syncStatusRepository) {
        this.orderRepository = orderRepository;
        this.visitReportRepository = visitReportRepository;
        this.clientRepository = clientRepository;
        this.syncStatusRepository = syncStatusRepository;
    }

    /**
     * Save or update sync status for a user
     */
    public SyncStatus updateSyncStatus(String username, int ordersCount, int visitsCount, String status) {
        SyncStatus syncStatus = syncStatusRepository.findByUsername(username)
                .orElse(new SyncStatus(username));

        syncStatus.setLastSyncTimestamp(LocalDateTime.now());
        syncStatus.setOrdersSynced(syncStatus.getOrdersSynced() + ordersCount);
        syncStatus.setVisitsSynced(syncStatus.getVisitsSynced() + visitsCount);
        syncStatus.setTotalSyncs(syncStatus.getTotalSyncs() + 1);
        syncStatus.setLastSyncStatus(status);

        return syncStatusRepository.save(syncStatus);
    }

    /**
     * Get all data that changed since a user's last sync
     */
    public Map<String, Object> getChangesSinceLastSync(String username, LocalDateTime since) {
        List<Order> updatedOrders = orderRepository.findByCreatedAtAfter(since);
        // Exclude user's own orders
        updatedOrders.removeIf(o -> o.getCommercialUsername().equals(username));

        List<Client> updatedClients = clientRepository.findByAssignedTo(username);

        return Map.of(
                "server_timestamp", LocalDateTime.now().toString(),
                "your_last_sync", since.toString(),
                "updated_orders_count", updatedOrders.size(),
                "updated_orders", updatedOrders,
                "updated_clients", updatedClients
        );
    }

    /**
     * Get sync history for a user
     */
    public SyncStatus getSyncStatus(String username) {
        return syncStatusRepository.findByUsername(username)
                .orElse(null);
    }

    /**
     * Get all users' sync status (for manager dashboard)
     */
    public List<SyncStatus> getAllSyncStatuses() {
        return syncStatusRepository.findAll();
    }
}