package com.passportsahayak.controller;

import com.passportsahayak.dto.CapacityResponse;
import com.passportsahayak.dto.QueueResponse;
import com.passportsahayak.dto.SlaStatusResponse;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.repository.AuditLogRepository;
import com.passportsahayak.service.MonitoringService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/monitoring")
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final AuditLogRepository auditLogRepository;

    public MonitoringController(MonitoringService monitoringService, AuditLogRepository auditLogRepository) {
        this.monitoringService = monitoringService;
        this.auditLogRepository = auditLogRepository;
    }

    private boolean isAuthorized(String role) {
        return "OFFICIAL".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private void logAudit(String action) {
        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setResource("Monitoring");
        auditLog.setDetails("Accessed " + action);
        // We use a dummy UUID as user is not properly authenticated
        auditLog.setUserId(UUID.randomUUID()); 
        auditLogRepository.save(auditLog);
    }

    @GetMapping("/slas/pv")
    public ResponseEntity<SlaStatusResponse> getPvSla(@RequestHeader("X-User-Role") String userRole) {
        if (!isAuthorized(userRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        SlaStatusResponse response = monitoringService.getPvSla();
        logAudit("VIEW_PV_SLA");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/capacity")
    public ResponseEntity<CapacityResponse> getCapacity(
            @RequestHeader("X-User-Role") String userRole,
            @RequestParam(required = false) String psk) {
        if (!isAuthorized(userRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        CapacityResponse response = monitoringService.getCapacity(psk);
        logAudit("VIEW_CAPACITY");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/queue")
    public ResponseEntity<QueueResponse> getQueue(@RequestHeader("X-User-Role") String userRole) {
        if (!isAuthorized(userRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        QueueResponse response = monitoringService.getQueue();
        logAudit("VIEW_QUEUE");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/slas/citizens-charter")
    public ResponseEntity<SlaStatusResponse> getCitizensCharterSla(@RequestHeader("X-User-Role") String userRole) {
        if (!isAuthorized(userRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        SlaStatusResponse response = monitoringService.getCitizensCharterSla();
        logAudit("VIEW_CITIZENS_CHARTER_SLA");
        return ResponseEntity.ok(response);
    }
}
