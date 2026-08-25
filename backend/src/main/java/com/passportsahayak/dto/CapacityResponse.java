package com.passportsahayak.dto;

public class CapacityResponse {
    private long totalCapacity;
    private long booked;
    private long available;
    private double utilizationPercentage;

    public CapacityResponse() {}

    public CapacityResponse(long totalCapacity, long booked, long available, double utilizationPercentage) {
        this.totalCapacity = totalCapacity;
        this.booked = booked;
        this.available = available;
        this.utilizationPercentage = utilizationPercentage;
    }

    public long getTotalCapacity() { return totalCapacity; }
    public void setTotalCapacity(long totalCapacity) { this.totalCapacity = totalCapacity; }
    public long getBooked() { return booked; }
    public void setBooked(long booked) { this.booked = booked; }
    public long getAvailable() { return available; }
    public void setAvailable(long available) { this.available = available; }
    public double getUtilizationPercentage() { return utilizationPercentage; }
    public void setUtilizationPercentage(double utilizationPercentage) { this.utilizationPercentage = utilizationPercentage; }
}
