package com.fixmate.repository.jpa;

import com.fixmate.domain.AppointmentStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataServiceAppointmentRepository extends JpaRepository<ServiceAppointmentEntity, Long> {

    List<ServiceAppointmentEntity> findAllByUserIdOrderByScheduledAtAsc(Long userId);

    List<ServiceAppointmentEntity> findAllByOrderByScheduledAtAsc();

    List<ServiceAppointmentEntity> findAllByScheduledAtBetweenAndStatusIn(
            LocalDateTime start,
            LocalDateTime end,
            Collection<AppointmentStatus> statuses
    );

    boolean existsByScheduledAtAndStatusIn(LocalDateTime scheduledAt, Collection<AppointmentStatus> statuses);
}
