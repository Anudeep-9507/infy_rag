package com.passportsahayak.controller;

import com.passportsahayak.dto.ApplicationStatusResponse;
import com.passportsahayak.service.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/{arn}/status")
    public ResponseEntity<ApplicationStatusResponse> getApplicationStatus(@PathVariable String arn) {
        if (arn == null || arn.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ARN cannot be empty");
        }
        
        return applicationService.getApplicationStatusByArn(arn)
                .map(app -> ResponseEntity.ok(new ApplicationStatusResponse(
                        app.getArn(),
                        app.getStatus().name(),
                        app.getApplicationType(),
                        app.getCurrentStage()
                )))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found with ARN: " + arn));
    }
}
