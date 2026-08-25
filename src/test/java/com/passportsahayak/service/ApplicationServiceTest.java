package com.passportsahayak.service;

import com.passportsahayak.entity.Application;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.repository.ApplicationRepository;
import com.passportsahayak.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private ApplicationService applicationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void getApplicationStatusByArn_validArn_returnsApplicationAndLogsAudit() {
        Application app = new Application();
        app.setId(UUID.randomUUID());
        app.setArn("ARN12345");

        when(applicationRepository.findByArn("ARN12345")).thenReturn(Optional.of(app));

        Optional<Application> result = applicationService.getApplicationStatusByArn("ARN12345");

        assertTrue(result.isPresent());
        assertEquals("ARN12345", result.get().getArn());

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog savedLog = captor.getValue();
        assertEquals("VIEW_APPLICATION_STATUS", savedLog.getAction());
        assertEquals("Application", savedLog.getResource());
        assertEquals(app.getId().toString(), savedLog.getResourceId());
    }

    @Test
    void getApplicationStatusByArn_unknownArn_returnsEmptyAndLogsFailedAudit() {
        when(applicationRepository.findByArn("UNKNOWN")).thenReturn(Optional.empty());

        Optional<Application> result = applicationService.getApplicationStatusByArn("UNKNOWN");

        assertFalse(result.isPresent());

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog savedLog = captor.getValue();
        assertEquals("VIEW_APPLICATION_STATUS_FAILED", savedLog.getAction());
        assertEquals("Application", savedLog.getResource());
        assertNull(savedLog.getResourceId());
    }
}
