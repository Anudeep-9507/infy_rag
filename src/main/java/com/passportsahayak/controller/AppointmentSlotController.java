package com.passportsahayak.controller;

import com.passportsahayak.dto.AppointmentSlotDto;
import com.passportsahayak.service.AppointmentSlotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/appointments/slots")
public class AppointmentSlotController {

    @Autowired
    private AppointmentSlotService appointmentSlotService;

    @GetMapping
    public ResponseEntity<List<AppointmentSlotDto>> getAvailableSlots(
            @RequestParam String psk,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        
        List<AppointmentSlotDto> slots = appointmentSlotService.getAvailableSlots(psk, date);
        return ResponseEntity.ok(slots);
    }
}
