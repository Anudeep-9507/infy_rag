package com.passportsahayak.service;

import com.passportsahayak.dto.CapacityResponse;
import com.passportsahayak.dto.QueueResponse;
import com.passportsahayak.dto.SlaStatusResponse;
import com.passportsahayak.entity.Application;
import com.passportsahayak.entity.ApplicationStatus;
import com.passportsahayak.entity.Appointment;
import com.passportsahayak.entity.AppointmentSlot;
import com.passportsahayak.repository.ApplicationRepository;
import com.passportsahayak.repository.AppointmentRepository;
import com.passportsahayak.repository.AppointmentSlotRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MonitoringService {

    private static final int PV_SLA_DAYS = 7;
    private static final int CITIZENS_CHARTER_SLA_DAYS = 30;

    private final ApplicationRepository applicationRepository;
    private final AppointmentSlotRepository appointmentSlotRepository;
    private final AppointmentRepository appointmentRepository;

    public MonitoringService(ApplicationRepository applicationRepository,
                             AppointmentSlotRepository appointmentSlotRepository,
                             AppointmentRepository appointmentRepository) {
        this.applicationRepository = applicationRepository;
        this.appointmentSlotRepository = appointmentSlotRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public SlaStatusResponse getPvSla() {
        List<Application> pvApps = applicationRepository.findByStatus(ApplicationStatus.POLICE_VERIFICATION_PENDING);
        
        long total = pvApps.size();
        long breached = 0;
        long withinSla = 0;
        
        LocalDateTime now = LocalDateTime.now();
        for (Application app : pvApps) {
            long daysElapsed = ChronoUnit.DAYS.between(app.getSubmittedAt(), now);
            if (daysElapsed > PV_SLA_DAYS) {
                breached++;
            } else {
                withinSla++;
            }
        }
        
        return new SlaStatusResponse(PV_SLA_DAYS, total, withinSla, breached);
    }

    public CapacityResponse getCapacity(String pskCode) {
        List<AppointmentSlot> slots;
        if (pskCode != null && !pskCode.isEmpty()) {
            slots = appointmentSlotRepository.findByPskCode(pskCode);
        } else {
            slots = appointmentSlotRepository.findAll();
        }
        
        long totalCapacity = slots.stream().mapToLong(AppointmentSlot::getMaxCapacity).sum();
        long bookedCount = slots.stream().mapToLong(AppointmentSlot::getBookedCount).sum();
        long available = totalCapacity - bookedCount;
        
        double utilization = totalCapacity == 0 ? 0.0 : ((double) bookedCount / totalCapacity) * 100.0;
        
        return new CapacityResponse(totalCapacity, bookedCount, available, utilization);
    }

    public QueueResponse getQueue() {
        List<Appointment> upcomingAppointments = appointmentRepository.findByStatusAndAppointmentDateGreaterThanEqual("BOOKED", LocalDate.now());
        
        Map<String, Long> pskCounts = upcomingAppointments.stream()
                .collect(Collectors.groupingBy(Appointment::getPskCode, Collectors.counting()));
                
        List<QueueResponse.PskQueue> psks = pskCounts.entrySet().stream()
                .map(e -> new QueueResponse.PskQueue(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
                
        long totalQueued = psks.stream().mapToLong(QueueResponse.PskQueue::getQueueCount).sum();
        
        return new QueueResponse(totalQueued, psks);
    }

    public SlaStatusResponse getCitizensCharterSla() {
        List<Application> allApps = applicationRepository.findAll();
        
        long total = allApps.size();
        long breached = 0;
        long withinSla = 0;
        
        LocalDateTime now = LocalDateTime.now();
        for (Application app : allApps) {
            long daysElapsed = ChronoUnit.DAYS.between(app.getSubmittedAt(), now);
            if (daysElapsed > CITIZENS_CHARTER_SLA_DAYS) {
                breached++;
            } else {
                withinSla++;
            }
        }
        
        return new SlaStatusResponse(CITIZENS_CHARTER_SLA_DAYS, total, withinSla, breached);
    }
}
