package com.passportsahayak.service;

import com.passportsahayak.dto.BookAppointmentRequest;
import com.passportsahayak.dto.BookAppointmentResponse;
import com.passportsahayak.dto.RefundPolicyResponse;
import com.passportsahayak.dto.RescheduleAppointmentRequest;
import com.passportsahayak.dto.SimpleMessageResponse;
import com.passportsahayak.entity.Appointment;
import com.passportsahayak.entity.AppointmentSlot;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.repository.AppointmentRepository;
import com.passportsahayak.repository.AppointmentSlotRepository;
import com.passportsahayak.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentSlotRepository appointmentSlotRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Transactional
    public BookAppointmentResponse bookAppointment(BookAppointmentRequest request, String appointmentType) {
        if (request.getSlotId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slot ID is required");
        }

        AppointmentSlot slot = appointmentSlotRepository.findById(request.getSlotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found"));

        if (slot.getBookedCount() >= slot.getMaxCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slot is full");
        }

        // Increment booked count
        slot.setBookedCount(slot.getBookedCount() + 1);
        appointmentSlotRepository.save(slot);

        // Create appointment
        Appointment appointment = new Appointment();
        appointment.setArn(request.getArn());
        appointment.setAppointmentType(appointmentType);
        appointment.setPskCode(slot.getPskCode());
        appointment.setAppointmentDate(slot.getAppointmentDate());
        appointment.setStartTime(slot.getStartTime());
        appointment.setEndTime(slot.getEndTime());
        appointment.setStatus("BOOKED");
        appointment = appointmentRepository.save(appointment);

        // Audit Log
        AuditLog auditLog = new AuditLog();
        auditLog.setAction("APPOINTMENT_BOOKED");
        auditLog.setResource("Appointment");
        auditLog.setResourceId(appointment.getBookingId().toString());
        auditLog.setDetails("Booked " + appointmentType + " appointment for PSK " + slot.getPskCode() + " on " + slot.getAppointmentDate());
        auditLogRepository.save(auditLog);

        // Build Response
        BookAppointmentResponse response = new BookAppointmentResponse();
        response.setBookingId(appointment.getBookingId());
        response.setAppointmentType(appointment.getAppointmentType());
        response.setPskCode(appointment.getPskCode());
        response.setAppointmentDate(appointment.getAppointmentDate());
        response.setStartTime(appointment.getStartTime());
        response.setEndTime(appointment.getEndTime());
        response.setStatus(appointment.getStatus());
        response.setMessage("Appointment booked successfully.");
        return response;
    }

    @Transactional
    public SimpleMessageResponse rescheduleAppointment(UUID id, RescheduleAppointmentRequest request) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        if (!"BOOKED".equals(appointment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Appointment cannot be rescheduled from status: " + appointment.getStatus());
        }

        AppointmentSlot targetSlot = appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                request.getPskCode(), request.getAppointmentDate(), request.getStartTime(), request.getEndTime())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Target slot not found"));

        if (targetSlot.getBookedCount() >= targetSlot.getMaxCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Target slot is full");
        }

        // Release old slot
        appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                appointment.getPskCode(), appointment.getAppointmentDate(), appointment.getStartTime(), appointment.getEndTime())
                .ifPresent(oldSlot -> {
                    if (oldSlot.getBookedCount() > 0) {
                        oldSlot.setBookedCount(oldSlot.getBookedCount() - 1);
                        appointmentSlotRepository.save(oldSlot);
                    }
                });

        // Book new slot
        targetSlot.setBookedCount(targetSlot.getBookedCount() + 1);
        appointmentSlotRepository.save(targetSlot);

        // Update appointment
        appointment.setPskCode(targetSlot.getPskCode());
        appointment.setAppointmentDate(targetSlot.getAppointmentDate());
        appointment.setStartTime(targetSlot.getStartTime());
        appointment.setEndTime(targetSlot.getEndTime());
        appointmentRepository.save(appointment);

        // Audit Log
        AuditLog auditLog = new AuditLog();
        auditLog.setAction("APPOINTMENT_RESCHEDULED");
        auditLog.setResource("Appointment");
        auditLog.setResourceId(appointment.getBookingId().toString());
        auditLog.setDetails("Rescheduled appointment to " + targetSlot.getAppointmentDate() + " " + targetSlot.getStartTime());
        auditLogRepository.save(auditLog);

        SimpleMessageResponse response = new SimpleMessageResponse();
        response.setMessage("Appointment rescheduled successfully.");
        response.setStatus("SUCCESS");
        return response;
    }

    @Transactional
    public RefundPolicyResponse cancelAppointment(UUID id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        if ("CANCELLED".equals(appointment.getStatus()) || "NO_SHOW".equals(appointment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Appointment is already cancelled or no-show");
        }

        appointment.setStatus("CANCELLED");
        appointmentRepository.save(appointment);

        // Release old slot
        appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                appointment.getPskCode(), appointment.getAppointmentDate(), appointment.getStartTime(), appointment.getEndTime())
                .ifPresent(oldSlot -> {
                    if (oldSlot.getBookedCount() > 0) {
                        oldSlot.setBookedCount(oldSlot.getBookedCount() - 1);
                        appointmentSlotRepository.save(oldSlot);
                    }
                });

        // Audit Log
        AuditLog auditLog = new AuditLog();
        auditLog.setAction("APPOINTMENT_CANCELLED");
        auditLog.setResource("Appointment");
        auditLog.setResourceId(appointment.getBookingId().toString());
        auditLog.setDetails("Cancelled appointment for booking " + appointment.getBookingId());
        auditLogRepository.save(auditLog);

        RefundPolicyResponse response = new RefundPolicyResponse();
        response.setBookingId(appointment.getBookingId());
        response.setStatus(appointment.getStatus());
        response.setRefundEligible(true);
        response.setRefundPolicy("Refund eligibility is subject to the applicable appointment cancellation policy.");
        response.setMessage("Appointment cancelled successfully.");
        return response;
    }

    @Transactional
    public SimpleMessageResponse updateAppointmentStatus(UUID id, String status) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        String oldStatus = appointment.getStatus();

        if ("CANCELLED".equals(status)) {
            if (!"CANCELLED".equals(oldStatus)) {
                // Release old slot
                appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                        appointment.getPskCode(), appointment.getAppointmentDate(), appointment.getStartTime(), appointment.getEndTime())
                        .ifPresent(oldSlot -> {
                            if (oldSlot.getBookedCount() > 0) {
                                oldSlot.setBookedCount(oldSlot.getBookedCount() - 1);
                                appointmentSlotRepository.save(oldSlot);
                            }
                        });
            }
        } else if (!"NO_SHOW".equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status for this operation.");
        }

        appointment.setStatus(status);
        appointmentRepository.save(appointment);

        // Audit Log
        AuditLog auditLog = new AuditLog();
        auditLog.setAction("APPOINTMENT_STATUS_UPDATED");
        auditLog.setResource("Appointment");
        auditLog.setResourceId(appointment.getBookingId().toString());
        auditLog.setDetails("Status updated to " + status);
        auditLogRepository.save(auditLog);

        SimpleMessageResponse response = new SimpleMessageResponse();
        response.setMessage("Appointment status updated successfully.");
        response.setStatus(status);
        return response;
    }
}
