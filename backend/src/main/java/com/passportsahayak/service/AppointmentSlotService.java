package com.passportsahayak.service;

import com.passportsahayak.dto.AppointmentSlotDto;
import com.passportsahayak.entity.AppointmentSlot;
import com.passportsahayak.repository.AppointmentSlotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AppointmentSlotService {

    @Autowired
    private AppointmentSlotRepository appointmentSlotRepository;

    public List<AppointmentSlotDto> getAvailableSlots(String pskCode, LocalDate date) {
        List<AppointmentSlot> slots = appointmentSlotRepository.findByPskCodeAndAppointmentDate(pskCode, date);

        return slots.stream()
                .filter(slot -> slot.getBookedCount() < slot.getMaxCapacity())
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private AppointmentSlotDto mapToDto(AppointmentSlot slot) {
        AppointmentSlotDto dto = new AppointmentSlotDto();
        dto.setId(slot.getId());
        dto.setPskCode(slot.getPskCode());
        dto.setAppointmentDate(slot.getAppointmentDate());
        dto.setStartTime(slot.getStartTime());
        dto.setEndTime(slot.getEndTime());
        dto.setMaxCapacity(slot.getMaxCapacity());
        dto.setBookedCount(slot.getBookedCount());
        return dto;
    }
}
