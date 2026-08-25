package com.passportsahayak.service;

import com.passportsahayak.entity.Application;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.repository.ApplicationRepository;
import com.passportsahayak.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final AuditLogRepository auditLogRepository;

    public ApplicationService(ApplicationRepository applicationRepository, AuditLogRepository auditLogRepository) {
        this.applicationRepository = applicationRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public Optional<Application> getApplicationStatusByArn(String arn) {
        Optional<Application> appOpt = applicationRepository.findByArn(arn);
        if (appOpt.isPresent()) {
            logAudit("VIEW_APPLICATION_STATUS", "Application", appOpt.get().getId().toString(), "User viewed status for ARN: " + arn);
        } else {
            logAudit("VIEW_APPLICATION_STATUS_FAILED", "Application", null, "Failed lookup for ARN: " + arn);
        }
        return appOpt;
    }

    private void logAudit(String action, String resource, String resourceId, String details) {
        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setResource(resource);
        auditLog.setResourceId(resourceId);
        auditLog.setDetails(details);
        // Using a dummy user ID for demo purposes as there is no real authentication
        auditLog.setUserId(UUID.fromString("00000000-0000-0000-0000-000000000000"));
        auditLogRepository.save(auditLog);
    }
}
