package com.fixmate.domain;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

public class ServiceAppointment {

    private final Long id;
    private final Long userId;
    private final Long userDeviceId;
    private final LocalDateTime scheduledAt;
    private final String issueDescription;
    private final AppointmentStatus status;
    private final Instant createdAt;

    public ServiceAppointment(
            Long id,
            Long userId,
            Long userDeviceId,
            LocalDateTime scheduledAt,
            String issueDescription,
            AppointmentStatus status,
            Instant createdAt
    ) {
        this.id = id;
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.userDeviceId = Objects.requireNonNull(userDeviceId, "userDeviceId must not be null");
        this.scheduledAt = Objects.requireNonNull(scheduledAt, "scheduledAt must not be null");
        this.issueDescription = Objects.requireNonNull(issueDescription, "issueDescription must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getUserDeviceId() {
        return userDeviceId;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public String getIssueDescription() {
        return issueDescription;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ServiceAppointment that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(userId, that.userId)
                && Objects.equals(userDeviceId, that.userDeviceId)
                && Objects.equals(scheduledAt, that.scheduledAt)
                && Objects.equals(issueDescription, that.issueDescription)
                && status == that.status
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, userId, userDeviceId, scheduledAt, issueDescription, status, createdAt);
    }

    @Override
    public String toString() {
        return "ServiceAppointment{id=" + id
                + ", userId=" + userId
                + ", userDeviceId=" + userDeviceId
                + ", scheduledAt=" + scheduledAt
                + ", status=" + status + '}';
    }
}
