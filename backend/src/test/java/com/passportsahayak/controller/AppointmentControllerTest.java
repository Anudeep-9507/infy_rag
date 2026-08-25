package com.passportsahayak.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.passportsahayak.dto.BookAppointmentRequest;
import com.passportsahayak.dto.BookAppointmentResponse;
import com.passportsahayak.dto.RefundPolicyResponse;
import com.passportsahayak.dto.RescheduleAppointmentRequest;
import com.passportsahayak.dto.SimpleMessageResponse;
import com.passportsahayak.dto.UpdateAppointmentStatusRequest;
import com.passportsahayak.service.AppointmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AppointmentController.class)
public class AppointmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppointmentService appointmentService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testBookFreshAppointment_Success() throws Exception {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());
        request.setArn("ARN123");

        BookAppointmentResponse response = new BookAppointmentResponse();
        response.setBookingId(UUID.randomUUID());
        response.setAppointmentType("FRESH");
        response.setPskCode("PSK-01");
        response.setAppointmentDate(LocalDate.of(2026, 9, 1));
        response.setStartTime(LocalTime.of(10, 0));
        response.setEndTime(LocalTime.of(10, 30));
        response.setStatus("BOOKED");
        response.setMessage("Appointment booked successfully.");

        when(appointmentService.bookAppointment(any(BookAppointmentRequest.class), eq("FRESH")))
                .thenReturn(response);

        mockMvc.perform(post("/appointments/fresh/book")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appointmentType").value("FRESH"))
                .andExpect(jsonPath("$.status").value("BOOKED"));
    }

    @Test
    public void testBookRenewalAppointment_Success() throws Exception {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());
        request.setArn("ARN123");

        BookAppointmentResponse response = new BookAppointmentResponse();
        response.setBookingId(UUID.randomUUID());
        response.setAppointmentType("RENEWAL");
        response.setStatus("BOOKED");

        when(appointmentService.bookAppointment(any(BookAppointmentRequest.class), eq("RENEWAL")))
                .thenReturn(response);

        mockMvc.perform(post("/appointments/renewal/book")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appointmentType").value("RENEWAL"));
    }
    
    @Test
    public void testBookAppointment_SlotNotFound() throws Exception {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());
        request.setArn("ARN123");
        
        when(appointmentService.bookAppointment(any(BookAppointmentRequest.class), eq("FRESH")))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found"));

        mockMvc.perform(post("/appointments/fresh/book")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }
    
    @Test
    public void testBookAppointment_SlotFull() throws Exception {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSlotId(UUID.randomUUID());
        request.setArn("ARN123");
        
        when(appointmentService.bookAppointment(any(BookAppointmentRequest.class), eq("FRESH")))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Slot is full"));

        mockMvc.perform(post("/appointments/fresh/book")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    public void testRescheduleAppointment_Success() throws Exception {
        UUID id = UUID.randomUUID();
        RescheduleAppointmentRequest request = new RescheduleAppointmentRequest();
        request.setPskCode("PSK-01");
        request.setAppointmentDate(LocalDate.of(2026, 9, 5));
        request.setStartTime(LocalTime.of(10, 0));
        request.setEndTime(LocalTime.of(10, 30));

        SimpleMessageResponse response = new SimpleMessageResponse();
        response.setMessage("Appointment rescheduled successfully.");
        response.setStatus("SUCCESS");

        when(appointmentService.rescheduleAppointment(eq(id), any(RescheduleAppointmentRequest.class))).thenReturn(response);

        mockMvc.perform(put("/appointments/" + id + "/reschedule")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Appointment rescheduled successfully."))
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    public void testCancelAppointment_Success() throws Exception {
        UUID id = UUID.randomUUID();
        RefundPolicyResponse response = new RefundPolicyResponse();
        response.setBookingId(UUID.randomUUID());
        response.setStatus("CANCELLED");
        response.setRefundEligible(true);
        response.setMessage("Appointment cancelled successfully.");

        when(appointmentService.cancelAppointment(id)).thenReturn(response);

        mockMvc.perform(delete("/appointments/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.refundEligible").value(true));
    }

    @Test
    public void testUpdateAppointmentStatus_Success() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateAppointmentStatusRequest request = new UpdateAppointmentStatusRequest();
        request.setStatus("CANCELLED");

        SimpleMessageResponse response = new SimpleMessageResponse();
        response.setMessage("Appointment status updated successfully.");
        response.setStatus("CANCELLED");

        when(appointmentService.updateAppointmentStatus(eq(id), eq("CANCELLED"))).thenReturn(response);

        mockMvc.perform(put("/appointments/" + id + "/status")
                .header("X-User-Role", "OFFICIAL")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    public void testUpdateAppointmentStatus_Forbidden() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateAppointmentStatusRequest request = new UpdateAppointmentStatusRequest();
        request.setStatus("CANCELLED");

        mockMvc.perform(put("/appointments/" + id + "/status")
                .header("X-User-Role", "APPLICANT")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
