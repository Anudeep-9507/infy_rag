package com.passportsahayak.dto;

import java.util.UUID;

public class BookAppointmentRequest {
    private UUID slotId;
    private String arn; // Optional

    // Getters and Setters
    public UUID getSlotId() { return slotId; }
    public void setSlotId(UUID slotId) { this.slotId = slotId; }
    public String getArn() { return arn; }
    public void setArn(String arn) { this.arn = arn; }
}
