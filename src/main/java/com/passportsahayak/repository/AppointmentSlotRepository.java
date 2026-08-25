package com.passportsahayak.repository;

import com.passportsahayak.entity.AppointmentSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AppointmentSlotRepository extends JpaRepository<AppointmentSlot, UUID> {
    List<AppointmentSlot> findByPskCodeAndAppointmentDate(String pskCode, LocalDate appointmentDate);
    Optional<AppointmentSlot> findByPskCodeAndAppointmentDateAndStartTimeAndEndTime(String pskCode, LocalDate appointmentDate, LocalTime startTime, LocalTime endTime);
    List<AppointmentSlot> findByPskCode(String pskCode);
}
