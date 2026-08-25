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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private AppointmentSlotRepository appointmentSlotRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AppointmentService appointmentService;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testBookAppointment_Success() {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());
        request.setArn("ARN12345");

        AppointmentSlot slot = new AppointmentSlot();
        slot.setId(request.getSlotId());
        slot.setPskCode("PSK-01");
        slot.setAppointmentDate(LocalDate.now());
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(10, 30));
        slot.setMaxCapacity(10);
        slot.setBookedCount(0);

        when(appointmentSlotRepository.findById(request.getSlotId())).thenReturn(Optional.of(slot));

        Appointment savedAppt = new Appointment();
        savedAppt.setBookingId(UUID.randomUUID());
        savedAppt.setAppointmentType("FRESH");
        savedAppt.setPskCode("PSK-01");
        savedAppt.setAppointmentDate(slot.getAppointmentDate());
        savedAppt.setStartTime(slot.getStartTime());
        savedAppt.setEndTime(slot.getEndTime());
        savedAppt.setStatus("BOOKED");

        when(appointmentRepository.save(any(Appointment.class))).thenReturn(savedAppt);

        BookAppointmentResponse response = appointmentService.bookAppointment(request, "FRESH");

        assertNotNull(response);
        assertEquals("FRESH", response.getAppointmentType());
        assertEquals(savedAppt.getBookingId(), response.getBookingId());
        
        verify(appointmentSlotRepository).save(slot);
        assertEquals(1, slot.getBookedCount()); // Capacity incremented
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    public void testBookAppointment_SlotFull() {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());
        
        AppointmentSlot slot = new AppointmentSlot();
        slot.setId(request.getSlotId());
        slot.setMaxCapacity(10);
        slot.setBookedCount(10); // Full

        when(appointmentSlotRepository.findById(request.getSlotId())).thenReturn(Optional.of(slot));

        assertThrows(ResponseStatusException.class, () -> {
            appointmentService.bookAppointment(request, "FRESH");
        });
        
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    public void testBookAppointment_SlotNotFound() {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());

        when(appointmentSlotRepository.findById(request.getSlotId())).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> {
            appointmentService.bookAppointment(request, "FRESH");
        });
    }

    @Test
    public void testRescheduleAppointment_Success() {
        UUID id = UUID.randomUUID();
        RescheduleAppointmentRequest request = new RescheduleAppointmentRequest();
        request.setPskCode("PSK-NEW");
        request.setAppointmentDate(LocalDate.now().plusDays(1));
        request.setStartTime(LocalTime.of(11, 0));
        request.setEndTime(LocalTime.of(11, 30));

        Appointment oldAppt = new Appointment();
        oldAppt.setId(id);
        oldAppt.setBookingId(UUID.randomUUID());
        oldAppt.setPskCode("PSK-OLD");
        oldAppt.setAppointmentDate(LocalDate.now());
        oldAppt.setStartTime(LocalTime.of(10, 0));
        oldAppt.setEndTime(LocalTime.of(10, 30));
        oldAppt.setStatus("BOOKED");

        AppointmentSlot oldSlot = new AppointmentSlot();
        oldSlot.setBookedCount(1);

        AppointmentSlot newSlot = new AppointmentSlot();
        newSlot.setPskCode("PSK-NEW");
        newSlot.setAppointmentDate(request.getAppointmentDate());
        newSlot.setStartTime(request.getStartTime());
        newSlot.setEndTime(request.getEndTime());
        newSlot.setMaxCapacity(10);
        newSlot.setBookedCount(5);

        when(appointmentRepository.findById(id)).thenReturn(Optional.of(oldAppt));
        when(appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                request.getPskCode(), request.getAppointmentDate(), request.getStartTime(), request.getEndTime()))
                .thenReturn(Optional.of(newSlot));
        when(appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                oldAppt.getPskCode(), oldAppt.getAppointmentDate(), oldAppt.getStartTime(), oldAppt.getEndTime()))
                .thenReturn(Optional.of(oldSlot));

        SimpleMessageResponse response = appointmentService.rescheduleAppointment(id, request);

        assertEquals("SUCCESS", response.getStatus());
        assertEquals(0, oldSlot.getBookedCount());
        assertEquals(6, newSlot.getBookedCount());
        verify(appointmentRepository).save(oldAppt);
        assertEquals("PSK-NEW", oldAppt.getPskCode());
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    public void testCancelAppointment_Success() {
        UUID id = UUID.randomUUID();
        Appointment appt = new Appointment();
        appt.setId(id);
        appt.setBookingId(UUID.randomUUID());
        appt.setPskCode("PSK-01");
        appt.setAppointmentDate(LocalDate.now());
        appt.setStartTime(LocalTime.of(10, 0));
        appt.setEndTime(LocalTime.of(10, 30));
        appt.setStatus("BOOKED");

        AppointmentSlot slot = new AppointmentSlot();
        slot.setBookedCount(1);

        when(appointmentRepository.findById(id)).thenReturn(Optional.of(appt));
        when(appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                appt.getPskCode(), appt.getAppointmentDate(), appt.getStartTime(), appt.getEndTime()))
                .thenReturn(Optional.of(slot));

        RefundPolicyResponse response = appointmentService.cancelAppointment(id);

        assertEquals("CANCELLED", response.getStatus());
        assertTrue(response.isRefundEligible());
        assertEquals(0, slot.getBookedCount());
        assertEquals("CANCELLED", appt.getStatus());
        verify(appointmentRepository).save(appt);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    public void testUpdateAppointmentStatus_Success() {
        UUID id = UUID.randomUUID();
        Appointment appt = new Appointment();
        appt.setId(id);
        appt.setBookingId(UUID.randomUUID());
        appt.setPskCode("PSK-01");
        appt.setAppointmentDate(LocalDate.now());
        appt.setStartTime(LocalTime.of(10, 0));
        appt.setEndTime(LocalTime.of(10, 30));
        appt.setStatus("BOOKED");

        AppointmentSlot slot = new AppointmentSlot();
        slot.setBookedCount(1);

        when(appointmentRepository.findById(id)).thenReturn(Optional.of(appt));
        when(appointmentSlotRepository.findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(
                appt.getPskCode(), appt.getAppointmentDate(), appt.getStartTime(), appt.getEndTime()))
                .thenReturn(Optional.of(slot));

        SimpleMessageResponse response = appointmentService.updateAppointmentStatus(id, "CANCELLED");

        assertEquals("CANCELLED", response.getStatus());
        assertEquals(0, slot.getBookedCount());
        assertEquals("CANCELLED", appt.getStatus());
        verify(appointmentRepository).save(appt);
        verify(auditLogRepository).save(any(AuditLog.class));
    }
}
