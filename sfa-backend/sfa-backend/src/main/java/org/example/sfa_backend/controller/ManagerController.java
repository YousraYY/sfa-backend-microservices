package org.example.sfa_backend.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.sfa_backend.entity.Order;
import org.example.sfa_backend.entity.SyncStatus;
import org.example.sfa_backend.repository.ClientRepository;
import org.example.sfa_backend.repository.OrderRepository;
import org.example.sfa_backend.service.SyncService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/manager")
@Tag(name = "Manager", description = "Tableau de bord et supervision")
@SecurityRequirement(name = "Keycloak")
public class ManagerController {

    private final OrderRepository orderRepository;
    private final ClientRepository clientRepository;
    private final SyncService syncService;

    public ManagerController(OrderRepository orderRepository,
                             ClientRepository clientRepository,
                             SyncService syncService) {
        this.orderRepository = orderRepository;
        this.clientRepository = clientRepository;
        this.syncService = syncService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('MANAGER')")
    public Map<String, Object> getDashboard(@AuthenticationPrincipal Jwt jwt) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);

        long ordersToday = orderRepository.countByCreatedAtBetween(startOfDay, endOfDay);
        long totalClients = clientRepository.count();

        return Map.of(
                "message", "Manager Dashboard",
                "manager", jwt.getClaimAsString("preferred_username"),
                "stats", Map.of(
                        "total_clients", totalClients,
                        "orders_today", ordersToday,
                        "active_commercials", 8,
                        "visit_completion_rate", "87%"
                )
        );
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('MANAGER')")
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @GetMapping("/orders/pending")
    @PreAuthorize("hasRole('MANAGER')")
    public List<Order> getPendingOrders() {
        return orderRepository.findBySyncStatus("PENDING_SYNC");
    }

    @GetMapping("/profile")
    @PreAuthorize("hasAnyRole('MANAGER', 'COMMERCIAL')")
    public Map<String, Object> getProfile(@AuthenticationPrincipal Jwt jwt) {
        return Map.of(
                "username", jwt.getClaimAsString("preferred_username"),
                "email", jwt.getClaimAsString("email"),
                "name", jwt.getClaimAsString("name"),
                "roles", jwt.getClaimAsMap("realm_access").get("roles")
        );
    }

    @GetMapping("/sync-status")
    @PreAuthorize("hasRole('MANAGER')")
    public List<SyncStatus> getAllSyncStatuses() {
        return syncService.getAllSyncStatuses();
    }
}
