package com.fixmate.repository.jpa;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.repository.ServiceAppointmentRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaServiceAppointmentRepository implements ServiceAppointmentRepository {

    private static final List<AppointmentStatus> ACTIVE_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.BOOKED
    );

    private final SpringDataServiceAppointmentRepository springDataServiceAppointmentRepository;
    private final SpringDataUserRepository springDataUserRepository;
    private final SpringDataUserDeviceRepository springDataUserDeviceRepository;

    public JpaServiceAppointmentRepository(
            SpringDataServiceAppointmentRepository springDataServiceAppointmentRepository,
            SpringDataUserRepository springDataUserRepository,
            SpringDataUserDeviceRepository springDataUserDeviceRepository
    ) {
        this.springDataServiceAppointmentRepository = Objects.requireNonNull(
                springDataServiceAppointmentRepository,
                "springDataServiceAppointmentRepository must not be null"
        );
        this.springDataUserRepository = Objects.requireNonNull(
                springDataUserRepository,
                "springDataUserRepository must not be null"
        );
        this.springDataUserDeviceRepository = Objects.requireNonNull(
                springDataUserDeviceRepository,
                "springDataUserDeviceRepository must not be null"
        );
    }

    @Override
    @Transactional
    public ServiceAppointment save(ServiceAppointment appointment) {
        Objects.requireNonNull(appointment, "appointment must not be null");
        UserEntity userRef = springDataUserRepository.getReferenceById(appointment.getUserId());
        UserDeviceEntity userDeviceRef = springDataUserDeviceRepository.getReferenceById(appointment.getUserDeviceId());

        ServiceAppointmentEntity entity = new ServiceAppointmentEntity(
                appointment.getId(),
                userRef,
                userDeviceRef,
                appointment.getScheduledAt(),
                appointment.getIssueDescription(),
                appointment.getStatus(),
                appointment.getCreatedAt()
        );
        ServiceAppointmentEntity saved = springDataServiceAppointmentRepository.saveAndFlush(entity);
        return new ServiceAppointment(
                saved.getId(),
                appointment.getUserId(),
                appointment.getUserDeviceId(),
                saved.getScheduledAt(),
                appointment.getIssueDescription(),
                appointment.getStatus(),
                saved.getCreatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ServiceAppointment> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return springDataServiceAppointmentRepository.findById(id).map(ServiceAppointmentEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceAppointment> findAllByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return springDataServiceAppointmentRepository.findAllByUserIdOrderByScheduledAtAsc(userId).stream()
                .map(ServiceAppointmentEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceAppointment> findAll() {
        return springDataServiceAppointmentRepository.findAllByOrderByScheduledAtAsc().stream()
                .map(ServiceAppointmentEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocalDateTime> findBookedSlotsBetween(LocalDateTime start, LocalDateTime end) {
        return findActiveAppointmentsBetween(start, end).stream()
                .map(ServiceAppointment::getScheduledAt)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceAppointment> findActiveAppointmentsBetween(LocalDateTime start, LocalDateTime end) {
        Objects.requireNonNull(start, "start must not be null");
        Objects.requireNonNull(end, "end must not be null");
        return springDataServiceAppointmentRepository
                .findAllByScheduledAtBetweenAndStatusIn(start, end, ACTIVE_STATUSES)
                .stream()
                .map(ServiceAppointmentEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBookedSlotAt(LocalDateTime scheduledAt) {
        if (scheduledAt == null) {
            return false;
        }
        return springDataServiceAppointmentRepository.existsByScheduledAtAndStatusIn(
                scheduledAt,
                ACTIVE_STATUSES
        );
    }

    @Override
    @Transactional
    public boolean updateStatus(Long id, AppointmentStatus status) {
        if (id == null || status == null) {
            return false;
        }
        Optional<ServiceAppointmentEntity> existing = springDataServiceAppointmentRepository.findById(id);
        if (existing.isEmpty()) {
            return false;
        }
        ServiceAppointmentEntity entity = existing.get();
        entity.setStatus(status);
        springDataServiceAppointmentRepository.saveAndFlush(entity);
        return true;
    }
}
