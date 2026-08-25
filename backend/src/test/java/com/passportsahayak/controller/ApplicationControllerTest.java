package com.passportsahayak.controller;

import com.passportsahayak.entity.Application;
import com.passportsahayak.entity.ApplicationStatus;
import com.passportsahayak.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ApplicationController.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApplicationService applicationService;

    @Test
    void getApplicationStatus_validArn_returnsStatus() throws Exception {
        Application app = new Application();
        app.setId(UUID.randomUUID());
        app.setArn("ARN12345");
        app.setStatus(ApplicationStatus.SUBMITTED);
        app.setApplicationType("FRESH");
        app.setCurrentStage("Initial Review");

        when(applicationService.getApplicationStatusByArn(eq("ARN12345"))).thenReturn(Optional.of(app));

        mockMvc.perform(get("/applications/ARN12345/status")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arn").value("ARN12345"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.applicationType").value("FRESH"))
                .andExpect(jsonPath("$.currentStage").value("Initial Review"));
    }

    @Test
    void getApplicationStatus_unknownArn_returnsNotFound() throws Exception {
        when(applicationService.getApplicationStatusByArn(eq("UNKNOWN"))).thenReturn(Optional.empty());

        mockMvc.perform(get("/applications/UNKNOWN/status")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void getApplicationStatus_blankArn_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/applications/ /status")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
}
