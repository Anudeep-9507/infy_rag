package com.passportsahayak.dto;

import java.util.UUID;

public class RefundPolicyResponse {
    private UUID bookingId;
    private String status;
    private boolean refundEligible;
    private String refundPolicy;
    private String message;

    public UUID getBookingId() { return bookingId; }
    public void setBookingId(UUID bookingId) { this.bookingId = bookingId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isRefundEligible() { return refundEligible; }
    public void setRefundEligible(boolean refundEligible) { this.refundEligible = refundEligible; }

    public String getRefundPolicy() { return refundPolicy; }
    public void setRefundPolicy(String refundPolicy) { this.refundPolicy = refundPolicy; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
