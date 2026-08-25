package com.passportsahayak.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public class RescheduleAppointmentRequest {
    private String pskCode;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;

    public String getPskCode() { return pskCode; }
    public void setPskCode(String pskCode) { this.pskCode = pskCode; }

    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate appointmentDate) { this.appointmentDate = appointmentDate; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
}
