package org.example.sfa_backend.dto;

import org.example.sfa_backend.entity.Order;
import org.example.sfa_backend.entity.VisitReport;

import java.util.List;

public class SyncUploadRequest {
    private List<Order> orders;
    private List<VisitReport> visits;
    private String lastSync; // ISO timestamp of last sync

    public List<Order> getOrders() { return orders; }
    public void setOrders(List<Order> orders) { this.orders = orders; }

    public List<VisitReport> getVisits() { return visits; }
    public void setVisits(List<VisitReport> visits) { this.visits = visits; }

    public String getLastSync() { return lastSync; }
    public void setLastSync(String lastSync) { this.lastSync = lastSync; }
}