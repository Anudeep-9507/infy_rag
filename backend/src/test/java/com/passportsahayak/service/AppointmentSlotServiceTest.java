package com.passportsahayak.service;

import com.passportsahayak.dto.AppointmentSlotDto;
import com.passportsahayak.entity.AppointmentSlot;
import com.passportsahayak.repository.AppointmentSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

public class AppointmentSlotServiceTest {

    @Mock
    private AppointmentSlotRepository appointmentSlotRepository;

    @InjectMocks
    private AppointmentSlotService appointmentSlotService;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testGetAvailableSlots_ExcludesFullSlots() {
        LocalDate date = LocalDate.of(2026, 9, 1);
        String psk = "PSK-HYD-01";

        AppointmentSlot slot1 = new AppointmentSlot();
        slot1.setId(UUID.randomUUID());
        slot1.setPskCode(psk);
        slot1.setAppointmentDate(date);
        slot1.setStartTime(LocalTime.of(10, 0));
        slot1.setEndTime(LocalTime.of(10, 30));
        slot1.setMaxCapacity(10);
        slot1.setBookedCount(5); // Available

        AppointmentSlot slot2 = new AppointmentSlot();
        slot2.setId(UUID.randomUUID());
        slot2.setPskCode(psk);
        slot2.setAppointmentDate(date);
        slot2.setStartTime(LocalTime.of(10, 30));
        slot2.setEndTime(LocalTime.of(11, 0));
        slot2.setMaxCapacity(10);
        slot2.setBookedCount(10); // Full

        when(appointmentSlotRepository.findByPskCodeAndAppointmentDate(psk, date))
                .thenReturn(Arrays.asList(slot1, slot2));

        List<AppointmentSlotDto> availableSlots = appointmentSlotService.getAvailableSlots(psk, date);

        assertEquals(1, availableSlots.size());
        assertEquals(slot1.getId(), availableSlots.get(0).getId());
    }
}
