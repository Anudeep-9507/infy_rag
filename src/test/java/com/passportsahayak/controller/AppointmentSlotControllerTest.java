package com.passportsahayak.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.passportsahayak.dto.AppointmentSlotDto;
import com.passportsahayak.service.AppointmentSlotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AppointmentSlotController.class)
public class AppointmentSlotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppointmentSlotService appointmentSlotService;

    @Test
    public void testGetAvailableSlots() throws Exception {
        LocalDate date = LocalDate.of(2026, 9, 1);
        String psk = "PSK-HYD-01";

        AppointmentSlotDto slot = new AppointmentSlotDto();
        slot.setId(UUID.randomUUID());
        slot.setPskCode(psk);
        slot.setAppointmentDate(date);
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(10, 30));
        slot.setMaxCapacity(10);
        slot.setBookedCount(5);

        when(appointmentSlotService.getAvailableSlots(psk, date))
                .thenReturn(Arrays.asList(slot));

        mockMvc.perform(get("/appointments/slots")
                .param("psk", psk)
                .param("date", "2026-09-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pskCode").value(psk))
                .andExpect(jsonPath("$[0].appointmentDate").value("2026-09-01"))
                .andExpect(jsonPath("$[0].startTime").value("10:00:00"));
    }
}
