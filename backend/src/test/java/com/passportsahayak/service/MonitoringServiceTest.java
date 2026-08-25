package com.passportsahayak.service;

import com.passportsahayak.dto.CapacityResponse;
import com.passportsahayak.dto.QueueResponse;
import com.passportsahayak.dto.SlaStatusResponse;
import com.passportsahayak.entity.Application;
import com.passportsahayak.entity.ApplicationStatus;
import com.passportsahayak.entity.Appointment;
import com.passportsahayak.entity.AppointmentSlot;
import com.passportsahayak.repository.ApplicationRepository;
import com.passportsahayak.repository.AppointmentRepository;
import com.passportsahayak.repository.AppointmentSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public class MonitoringServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private AppointmentSlotRepository appointmentSlotRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private MonitoringService monitoringService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void getPvSla_CalculatesCorrectly() {
        Application app1 = new Application();
        app1.setSubmittedAt(LocalDateTime.now().minusDays(10)); // Breached (SLA=7)
        Application app2 = new Application();
        app2.setSubmittedAt(LocalDateTime.now().minusDays(3)); // Within SLA

        when(applicationRepository.findByStatus(ApplicationStatus.POLICE_VERIFICATION_PENDING))
                .thenReturn(Arrays.asList(app1, app2));

        SlaStatusResponse response = monitoringService.getPvSla();

        assertEquals(7, response.getSlaDays());
        assertEquals(2, response.getTotalApplications());
        assertEquals(1, response.getWithinSla());
        assertEquals(1, response.getBreached());
    }

    @Test
    void getCapacity_CalculatesCorrectly() {
        AppointmentSlot slot1 = new AppointmentSlot();
        slot1.setMaxCapacity(50);
        slot1.setBookedCount(40);
        
        AppointmentSlot slot2 = new AppointmentSlot();
        slot2.setMaxCapacity(50);
        slot2.setBookedCount(32);

        when(appointmentSlotRepository.findAll()).thenReturn(Arrays.asList(slot1, slot2));

        CapacityResponse response = monitoringService.getCapacity(null);

        assertEquals(100, response.getTotalCapacity());
        assertEquals(72, response.getBooked());
        assertEquals(28, response.getAvailable());
        assertEquals(72.0, response.getUtilizationPercentage());
    }

    @Test
    void getCapacity_ZeroCapacity_HandlesSafely() {
        when(appointmentSlotRepository.findAll()).thenReturn(Collections.emptyList());

        CapacityResponse response = monitoringService.getCapacity(null);

        assertEquals(0, response.getTotalCapacity());
        assertEquals(0, response.getBooked());
        assertEquals(0, response.getAvailable());
        assertEquals(0.0, response.getUtilizationPercentage());
    }

    @Test
    void getQueue_CalculatesCorrectly() {
        Appointment app1 = new Appointment();
        app1.setPskCode("PSK-HYD-01");
        Appointment app2 = new Appointment();
        app2.setPskCode("PSK-HYD-01");
        Appointment app3 = new Appointment();
        app3.setPskCode("PSK-HYD-02");

        when(appointmentRepository.findByStatusAndAppointmentDateGreaterThanEqual(eq("BOOKED"), any(LocalDate.class)))
                .thenReturn(Arrays.asList(app1, app2, app3));

        QueueResponse response = monitoringService.getQueue();

        assertEquals(3, response.getTotalQueued());
        assertEquals(2, response.getPsks().size());
        assertEquals(2, response.getPsks().stream().filter(p -> p.getPskCode().equals("PSK-HYD-01")).findFirst().get().getQueueCount());
    }

    @Test
    void getCitizensCharterSla_CalculatesCorrectly() {
        Application app1 = new Application();
        app1.setSubmittedAt(LocalDateTime.now().minusDays(35)); // Breached (SLA=30)
        Application app2 = new Application();
        app2.setSubmittedAt(LocalDateTime.now().minusDays(20)); // Within SLA

        when(applicationRepository.findAll()).thenReturn(Arrays.asList(app1, app2));

        SlaStatusResponse response = monitoringService.getCitizensCharterSla();

        assertEquals(30, response.getSlaDays());
        assertEquals(2, response.getTotalApplications());
        assertEquals(1, response.getWithinSla());
        assertEquals(1, response.getBreached());
    }
}
