package com.passportsahayak.dto;

import java.util.List;

public class QueueResponse {
    private long totalQueued;
    private List<PskQueue> psks;

    public QueueResponse() {}

    public QueueResponse(long totalQueued, List<PskQueue> psks) {
        this.totalQueued = totalQueued;
        this.psks = psks;
    }

    public long getTotalQueued() { return totalQueued; }
    public void setTotalQueued(long totalQueued) { this.totalQueued = totalQueued; }
    public List<PskQueue> getPsks() { return psks; }
    public void setPsks(List<PskQueue> psks) { this.psks = psks; }

    public static class PskQueue {
        private String pskCode;
        private long queueCount;

        public PskQueue() {}

        public PskQueue(String pskCode, long queueCount) {
            this.pskCode = pskCode;
            this.queueCount = queueCount;
        }

        public String getPskCode() { return pskCode; }
        public void setPskCode(String pskCode) { this.pskCode = pskCode; }
        public long getQueueCount() { return queueCount; }
        public void setQueueCount(long queueCount) { this.queueCount = queueCount; }
    }
}
