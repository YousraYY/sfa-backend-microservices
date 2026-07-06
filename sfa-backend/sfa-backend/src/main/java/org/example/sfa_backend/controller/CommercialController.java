package org.example.sfa_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.example.sfa_backend.entity.Client;
import org.example.sfa_backend.entity.Order;
import org.example.sfa_backend.entity.VisitReport;
import org.example.sfa_backend.repository.ClientRepository;
import org.example.sfa_backend.repository.VisitReportRepository;
import org.example.sfa_backend.repository.OrderRepository;
import org.example.sfa_backend.service.DeduplicationService;
import org.example.sfa_backend.service.RfmService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/commercial")
@Tag(name = "Commercial", description = "Opérations du commercial terrain")
@SecurityRequirement(name = "Keycloak")
public class CommercialController {

    private final ClientRepository clientRepository;
    private final OrderRepository orderRepository;
    private final VisitReportRepository visitReportRepository;
    private final DeduplicationService deduplicationService;
    private final RfmService rfmService;

    public CommercialController(ClientRepository clientRepository, OrderRepository orderRepository, VisitReportRepository visitReportRepository, DeduplicationService deduplicationService, RfmService rfmService) {
        this.clientRepository = clientRepository;
        this.orderRepository = orderRepository;
        this.visitReportRepository = visitReportRepository;
        this.deduplicationService = deduplicationService;
        this.rfmService = rfmService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Map<String, Object> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return Map.of(
                "username", jwt.getClaimAsString("preferred_username"),
                "email", jwt.getClaimAsString("email"),
                "name", jwt.getClaimAsString("name"),
                "roles", jwt.getClaimAsMap("realm_access").get("roles")
        );
    }

    @GetMapping("/tour")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Map<String, Object> getTodayTour(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        List<Client> clients = clientRepository.findByAssignedTo(username);

        return Map.of(
                "commercial", username,
                "date", LocalDateTime.now().toLocalDate().toString(),
                "total_clients", clients.size(),
                "clients", clients
        );
    }

    @GetMapping("/clients/{clientId}")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Client getClientDetails(@PathVariable String clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> new RuntimeException("Client not found: " + clientId));
    }

    @GetMapping("/clients")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Map<String, Object> getMyClients(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        String username = jwt.getClaimAsString("preferred_username");

        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        Page<Client> clientPage = clientRepository.findByAssignedTo(username, pageable);

        return Map.of(
                "clients", clientPage.getContent(),
                "current_page", clientPage.getNumber(),
                "total_pages", clientPage.getTotalPages(),
                "total_clients", clientPage.getTotalElements(),
                "page_size", clientPage.getSize()
        );
    }

    @PostMapping("/orders")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public Order createOrder(@AuthenticationPrincipal Jwt jwt, @RequestBody Order order) {
        order.setCommercialUsername(jwt.getClaimAsString("preferred_username"));
        order.setSyncStatus("PENDING_SYNC");
        return orderRepository.save(order);
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public List<Order> getMyOrders(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return orderRepository.findByCommercialUsername(username);
    }

    @Operation(summary = "Check-in at client location", description = "Enregistre le début d'une visite avec coordonnées GPS")
    @PostMapping("/visits/checkin")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public VisitReport checkIn(@AuthenticationPrincipal Jwt jwt, @RequestBody Map<String, Object> body) {
        VisitReport visit = new VisitReport();
        visit.setClientId((String) body.get("client_id"));
        visit.setCommercialUsername(jwt.getClaimAsString("preferred_username"));
        visit.setNotes("Check-in: " + body.getOrDefault("notes", ""));
        visit.setLatitude(body.get("latitude") != null ? Double.parseDouble(body.get("latitude").toString()) : null);
        visit.setLongitude(body.get("longitude") != null ? Double.parseDouble(body.get("longitude").toString()) : null);
        visit.setSyncStatus("PENDING_SYNC");
        visit.setLocalId(UUID.randomUUID().toString());
        visit.setClientVersion(System.currentTimeMillis());
        return visitReportRepository.save(visit);
    }

    @Operation(summary = "Check-out and submit visit report", description = "Finalise une visite avec photos, signature, notes")
    @PostMapping("/visits/checkout/{visitId}")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public VisitReport checkOut(@PathVariable String visitId, @RequestBody Map<String, Object> body) {
        VisitReport visit = visitReportRepository.findById(visitId)
                .orElseThrow(() -> new RuntimeException("Visit not found"));
        visit.setNotes(visit.getNotes() + " | Check-out: " + body.getOrDefault("notes", ""));
        visit.setHasPhotos(body.get("hasPhotos") != null ? (Boolean) body.get("hasPhotos") : false);
        visit.setHasSignature(body.get("hasSignature") != null ? (Boolean) body.get("hasSignature") : false);
        visit.setSyncStatus("PENDING_SYNC");
        return visitReportRepository.save(visit);
    }

    @GetMapping("/visits")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public List<VisitReport> getMyVisits(@AuthenticationPrincipal Jwt jwt) {
        return visitReportRepository.findByCommercialUsername(jwt.getClaimAsString("preferred_username"));
    }

    @GetMapping("/clients/deduplicate")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public List<Map<String, Object>> deduplicateClients(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0.8") double threshold) {
        String username = jwt.getClaimAsString("preferred_username");
        return deduplicationService.findDuplicates(username, threshold);
    }
    @GetMapping("/clients/segmentation")
    @PreAuthorize("hasRole('COMMERCIAL')")
    public List<Map<String, Object>> getSegmentation(@AuthenticationPrincipal Jwt jwt) {
        return rfmService.getSegmentation(jwt.getClaimAsString("preferred_username"));
    }
}