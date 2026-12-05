package model;

import java.sql.Timestamp;

/**
 * Represents a customer banking service application (LOAN or INVESTMENT).
 */
public class ServiceRequest {
    private int serviceId;
    private int userId;
    private String serviceType;
    private double amount;
    private String status;
    private Timestamp createdAt;

    public ServiceRequest() {}

    public ServiceRequest(int serviceId, int userId, String serviceType, double amount, String status, Timestamp createdAt) {
        this.serviceId = serviceId;
        this.userId = userId;
        this.serviceType = serviceType;
        this.amount = amount;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getServiceId() { return serviceId; }
    public void setServiceId(int serviceId) { this.serviceId = serviceId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
