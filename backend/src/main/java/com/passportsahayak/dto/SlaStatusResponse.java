package com.passportsahayak.dto;

public class SlaStatusResponse {
    private int slaDays;
    private long totalApplications;
    private long withinSla;
    private long breached;

    public SlaStatusResponse() {}

    public SlaStatusResponse(int slaDays, long totalApplications, long withinSla, long breached) {
        this.slaDays = slaDays;
        this.totalApplications = totalApplications;
        this.withinSla = withinSla;
        this.breached = breached;
    }

    public int getSlaDays() { return slaDays; }
    public void setSlaDays(int slaDays) { this.slaDays = slaDays; }
    public long getTotalApplications() { return totalApplications; }
    public void setTotalApplications(long totalApplications) { this.totalApplications = totalApplications; }
    public long getWithinSla() { return withinSla; }
    public void setWithinSla(long withinSla) { this.withinSla = withinSla; }
    public long getBreached() { return breached; }
    public void setBreached(long breached) { this.breached = breached; }
}
