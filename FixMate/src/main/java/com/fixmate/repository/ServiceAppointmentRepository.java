package com.fixmate.repository;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.ServiceAppointment;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ServiceAppointmentRepository {

    ServiceAppointment save(ServiceAppointment appointment);

    Optional<ServiceAppointment> findById(Long id);

    List<ServiceAppointment> findAllByUserId(Long userId);

    List<ServiceAppointment> findAll();

    List<LocalDateTime> findBookedSlotsBetween(LocalDateTime start, LocalDateTime end);

    List<ServiceAppointment> findActiveAppointmentsBetween(LocalDateTime start, LocalDateTime end);

    boolean existsBookedSlotAt(LocalDateTime scheduledAt);

    boolean updateStatus(Long id, AppointmentStatus status);
}
