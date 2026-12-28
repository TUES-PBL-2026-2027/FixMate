package com.fixmate.repository.jpa;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.ServiceAppointment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "service_appointments")
public class ServiceAppointmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_device_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserDeviceEntity userDevice;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Column(name = "issue_description", nullable = false, columnDefinition = "TEXT")
    private String issueDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ServiceAppointmentEntity() {
        // Required by JPA/Hibernate to instantiate entities via reflection.
    }

    public ServiceAppointmentEntity(
            Long id,
            UserEntity user,
            UserDeviceEntity userDevice,
            LocalDateTime scheduledAt,
            String issueDescription,
            AppointmentStatus status,
            Instant createdAt
    ) {
        this.id = id;
        this.user = user;
        this.userDevice = userDevice;
        this.scheduledAt = scheduledAt;
        this.issueDescription = issueDescription;
        this.status = status;
        this.createdAt = createdAt;
    }

    public ServiceAppointment toDomain() {
        return new ServiceAppointment(
                id,
                user.getId(),
                userDevice.getId(),
                scheduledAt,
                issueDescription,
                status,
                createdAt
        );
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }
}
