package com.passportsahayak.controller;

import com.passportsahayak.dto.BookAppointmentRequest;
import com.passportsahayak.dto.BookAppointmentResponse;
import com.passportsahayak.dto.RefundPolicyResponse;
import com.passportsahayak.dto.RescheduleAppointmentRequest;
import com.passportsahayak.dto.SimpleMessageResponse;
import com.passportsahayak.dto.UpdateAppointmentStatusRequest;
import com.passportsahayak.service.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @PostMapping("/fresh/book")
    public ResponseEntity<BookAppointmentResponse> bookFreshAppointment(@RequestBody BookAppointmentRequest request) {
        BookAppointmentResponse response = appointmentService.bookAppointment(request, "FRESH");
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/renewal/book")
    public ResponseEntity<BookAppointmentResponse> bookRenewalAppointment(@RequestBody BookAppointmentRequest request) {
        BookAppointmentResponse response = appointmentService.bookAppointment(request, "RENEWAL");
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/{id}/reschedule")
    public ResponseEntity<SimpleMessageResponse> rescheduleAppointment(@PathVariable UUID id, @RequestBody RescheduleAppointmentRequest request) {
        SimpleMessageResponse response = appointmentService.rescheduleAppointment(id, request);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<RefundPolicyResponse> cancelAppointment(@PathVariable UUID id) {
        RefundPolicyResponse response = appointmentService.cancelAppointment(id);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<SimpleMessageResponse> updateAppointmentStatus(
            @PathVariable UUID id,
            @RequestBody UpdateAppointmentStatusRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        if (role == null || (!role.equals("OFFICIAL") && !role.equals("ADMIN"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access Denied: Only OFFICIAL or ADMIN can manage appointment status.");
        }

        SimpleMessageResponse response = appointmentService.updateAppointmentStatus(id, request.getStatus());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
