package org.example.sfa_backend.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.sfa_backend.dto.SyncUploadRequest;
import org.example.sfa_backend.dto.SyncUploadResponse;
import org.example.sfa_backend.entity.*;
import org.example.sfa_backend.repository.*;
import org.example.sfa_backend.service.SyncService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.sfa_backend.kafka.OrderEventProducer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@RestController
@RequestMapping("/api/sync")
@Tag(name = "Synchronisation", description = "Synchronisation des données hors-ligne")
@SecurityRequirement(name = "Keycloak")
public class SyncController {

    private final OrderRepository orderRepository;
    private final VisitReportRepository visitReportRepository;
    private final ClientRepository clientRepository;
    private final SyncService syncService;
    private final OrderEventProducer orderEventProducer;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public SyncController(OrderRepository orderRepository,
                          VisitReportRepository visitReportRepository,
                          ClientRepository clientRepository,
                          SyncService syncService,
                          OrderEventProducer orderEventProducer) {
        this.orderRepository = orderRepository;
        this.visitReportRepository = visitReportRepository;
        this.clientRepository = clientRepository;
        this.syncService = syncService;
        this.orderEventProducer = orderEventProducer;
    }

    /**
     * Upload offline data and get changes since last sync
     */
    @PostMapping("/upload")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public SyncUploadResponse uploadSyncData(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody SyncUploadRequest request) {

        String username = jwt.getClaimAsString("preferred_username");
        SyncUploadResponse response = new SyncUploadResponse();
        int ordersAccepted = 0;
        int ordersRejected = 0;
        int visitsAccepted = 0;

        // Process orders
        if (request.getOrders() != null) {
            for (Order uploadedOrder : request.getOrders()) {
                try {
                    if (uploadedOrder.getLocalId() != null) {
                        Order existing = orderRepository.findByLocalId(uploadedOrder.getLocalId());
                        if (existing != null) {
                            // Update existing order
                            existing.setTotal(uploadedOrder.getTotal());
                            existing.setItems(uploadedOrder.getItems());
                            existing.setNotes(uploadedOrder.getNotes());
                            existing.setSyncStatus("SYNCED");
                            existing.setStatus(uploadedOrder.getStatus() != null ? uploadedOrder.getStatus() : "CONFIRMED");
                            orderRepository.save(existing);
                            ordersAccepted++;
                        } else {
                            // New order
                            saveNewOrder(uploadedOrder, username);
                            ordersAccepted++;
                        }
                    } else {
                        saveNewOrder(uploadedOrder, username);
                        ordersAccepted++;
                    }
                } catch (Exception e) {
                    ordersRejected++;
                    System.err.println("Error saving order: " + e.getMessage());
                }
            }
        }

        // Process visits
        if (request.getVisits() != null) {
            for (VisitReport uploadedVisit : request.getVisits()) {
                try {
                    saveNewVisit(uploadedVisit, username);
                    visitsAccepted++;
                } catch (Exception e) {
                    System.err.println("Error saving visit: " + e.getMessage());
                }
            }
        }

        // Determine what changed since user's last sync
        LocalDateTime since;
        if (request.getLastSync() != null) {
            since = LocalDateTime.ofInstant(Instant.parse(request.getLastSync()), ZoneId.systemDefault());
        } else {
            // First sync — get everything from last 7 days
            since = LocalDateTime.now().minusDays(7);
        }

        Map<String, Object> changes = syncService.getChangesSinceLastSync(username, since);

        // Update user's sync status
        syncService.updateSyncStatus(username, ordersAccepted, visitsAccepted,
                ordersRejected > 0 ? "PARTIAL" : "SUCCESS");

        // Build response
        response.setStatus(ordersRejected > 0 ? "PARTIAL" : "OK");
        response.setMessage("Sync: " + ordersAccepted + " orders, " + visitsAccepted + " visits. " +
                (ordersRejected > 0 ? ordersRejected + " rejected." : ""));
        response.setOrdersAccepted(ordersAccepted);
        response.setOrdersRejected(ordersRejected);
        response.setVisitsAccepted(visitsAccepted);
        response.setUpdatedClients((List<Client>) changes.get("updated_clients"));
        response.setRecentOrders((List<Order>) changes.get("updated_orders"));
        response.setServerTimestamp(LocalDateTime.now().toString());

        return response;
    }

    /**
     * Get my sync status (when did I last sync, how many items, etc.)
     */
    @GetMapping("/status")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public SyncStatus getMySyncStatus(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return syncService.getSyncStatus(username);
    }

    /**
     * Get all changes since a given timestamp
     */
    @GetMapping("/changes")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Map<String, Object> getChanges(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("since") String sinceTimestamp) {

        String username = jwt.getClaimAsString("preferred_username");
        LocalDateTime since = LocalDateTime.ofInstant(Instant.parse(sinceTimestamp), ZoneId.systemDefault());

        return syncService.getChangesSinceLastSync(username, since);
    }

    /**
     * Get pending items for this commercial
     */
    @GetMapping("/pending")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Map<String, Object> getPendingSyncs(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");

        List<Order> pendingOrders = orderRepository.findByCommercialUsername(username)
                .stream()
                .filter(o -> "PENDING_SYNC".equals(o.getSyncStatus()))
                .toList();

        List<VisitReport> pendingVisits = visitReportRepository.findByCommercialUsername(username)
                .stream()
                .filter(v -> "PENDING_SYNC".equals(v.getSyncStatus()))
                .toList();

        SyncStatus syncStatus = syncService.getSyncStatus(username);

        return Map.of(
                "pending_orders", pendingOrders.size(),
                "pending_visits", pendingVisits.size(),
                "orders", pendingOrders,
                "visits", pendingVisits,
                "last_sync", syncStatus != null ? syncStatus.getLastSyncTimestamp().toString() : "Never",
                "total_syncs", syncStatus != null ? syncStatus.getTotalSyncs() : 0
        );
    }

    // --- Helper methods ---

    private void saveNewOrder(Order uploadedOrder, String username) {
        Order newOrder = new Order();
        newOrder.setLocalId(uploadedOrder.getLocalId());
        newOrder.setClientId(uploadedOrder.getClientId() != null ? uploadedOrder.getClientId() : "unknown");
        newOrder.setCommercialUsername(username);
        newOrder.setTotal(uploadedOrder.getTotal() != null ? uploadedOrder.getTotal() : 0.0);
        newOrder.setStatus(uploadedOrder.getStatus() != null ? uploadedOrder.getStatus() : "PENDING");
        newOrder.setItems(uploadedOrder.getItems());
        newOrder.setNotes(uploadedOrder.getNotes());
        newOrder.setSyncStatus("SYNCED");
        newOrder.setClientVersion(uploadedOrder.getClientVersion());
        orderRepository.save(newOrder);
        try {
            String orderJson = objectMapper.writeValueAsString(newOrder);
            orderEventProducer.sendOrderEvent(String.valueOf(newOrder.getId()), orderJson);
        } catch (Exception e) {
            System.err.println("Failed to publish Kafka event: " + e.getMessage());
        }
    }

    private void saveNewVisit(VisitReport uploadedVisit, String username) {
        VisitReport newVisit = new VisitReport();
        newVisit.setLocalId(uploadedVisit.getLocalId());
        newVisit.setClientId(uploadedVisit.getClientId() != null ? uploadedVisit.getClientId() : "unknown");
        newVisit.setCommercialUsername(username);
        newVisit.setNotes(uploadedVisit.getNotes());
        newVisit.setHasPhotos(uploadedVisit.getHasPhotos() != null ? uploadedVisit.getHasPhotos() : false);
        newVisit.setHasSignature(uploadedVisit.getHasSignature() != null ? uploadedVisit.getHasSignature() : false);
        newVisit.setLatitude(uploadedVisit.getLatitude());
        newVisit.setLongitude(uploadedVisit.getLongitude());
        newVisit.setSyncStatus("SYNCED");
        newVisit.setClientVersion(uploadedVisit.getClientVersion());
        visitReportRepository.save(newVisit);
    }
}