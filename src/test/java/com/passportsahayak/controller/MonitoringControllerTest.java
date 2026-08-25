package com.passportsahayak.controller;

import com.passportsahayak.dto.CapacityResponse;
import com.passportsahayak.dto.QueueResponse;
import com.passportsahayak.dto.SlaStatusResponse;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.repository.AuditLogRepository;
import com.passportsahayak.service.MonitoringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class MonitoringControllerTest {

    @Mock
    private MonitoringService monitoringService;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private MonitoringController monitoringController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void getPvSla_Admin_ReturnsOk() {
        SlaStatusResponse mockResponse = new SlaStatusResponse(7, 10, 7, 3);
        when(monitoringService.getPvSla()).thenReturn(mockResponse);

        ResponseEntity<SlaStatusResponse> response = monitoringController.getPvSla("ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(mockResponse, response.getBody());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    void getPvSla_Applicant_ReturnsForbidden() {
        ResponseEntity<SlaStatusResponse> response = monitoringController.getPvSla("APPLICANT");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    @Test
    void getCapacity_Official_ReturnsOk() {
        CapacityResponse mockResponse = new CapacityResponse(100, 72, 28, 72.0);
        when(monitoringService.getCapacity(null)).thenReturn(mockResponse);

        ResponseEntity<CapacityResponse> response = monitoringController.getCapacity("OFFICIAL", null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(mockResponse, response.getBody());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    void getCapacity_Official_WithPsk_ReturnsOk() {
        CapacityResponse mockResponse = new CapacityResponse(100, 72, 28, 72.0);
        when(monitoringService.getCapacity("PSK-HYD-01")).thenReturn(mockResponse);

        ResponseEntity<CapacityResponse> response = monitoringController.getCapacity("OFFICIAL", "PSK-HYD-01");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(mockResponse, response.getBody());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    void getQueue_Admin_ReturnsOk() {
        QueueResponse mockResponse = new QueueResponse(12, Collections.singletonList(new QueueResponse.PskQueue("PSK-HYD-01", 12)));
        when(monitoringService.getQueue()).thenReturn(mockResponse);

        ResponseEntity<QueueResponse> response = monitoringController.getQueue("ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(mockResponse, response.getBody());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    void getCitizensCharterSla_Official_ReturnsOk() {
        SlaStatusResponse mockResponse = new SlaStatusResponse(30, 20, 17, 3);
        when(monitoringService.getCitizensCharterSla()).thenReturn(mockResponse);

        ResponseEntity<SlaStatusResponse> response = monitoringController.getCitizensCharterSla("OFFICIAL");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(mockResponse, response.getBody());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }
}
