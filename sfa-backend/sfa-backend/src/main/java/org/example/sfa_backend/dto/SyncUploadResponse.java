package org.example.sfa_backend.dto;

import org.example.sfa_backend.entity.Client;
import org.example.sfa_backend.entity.Order;

import java.util.List;
import java.util.Map;

public class SyncUploadResponse {
    private String status; // OK, PARTIAL, ERROR
    private String message;
    private int ordersAccepted;
    private int ordersRejected;
    private int visitsAccepted;
    private List<Map<String, String>> conflicts;
    private List<Client> updatedClients;
    private List<Order> recentOrders; // orders synced by other commercials
    private String serverTimestamp;

    // Getters and Setters
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public int getOrdersAccepted() { return ordersAccepted; }
    public void setOrdersAccepted(int ordersAccepted) { this.ordersAccepted = ordersAccepted; }

    public int getOrdersRejected() { return ordersRejected; }
    public void setOrdersRejected(int ordersRejected) { this.ordersRejected = ordersRejected; }

    public int getVisitsAccepted() { return visitsAccepted; }
    public void setVisitsAccepted(int visitsAccepted) { this.visitsAccepted = visitsAccepted; }

    public List<Map<String, String>> getConflicts() { return conflicts; }
    public void setConflicts(List<Map<String, String>> conflicts) { this.conflicts = conflicts; }

    public List<Client> getUpdatedClients() { return updatedClients; }
    public void setUpdatedClients(List<Client> updatedClients) { this.updatedClients = updatedClients; }

    public List<Order> getRecentOrders() { return recentOrders; }
    public void setRecentOrders(List<Order> recentOrders) { this.recentOrders = recentOrders; }

    public String getServerTimestamp() { return serverTimestamp; }
    public void setServerTimestamp(String serverTimestamp) { this.serverTimestamp = serverTimestamp; }
}