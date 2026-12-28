package com.fixmate.presentation.dto;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.ServiceAppointment;
import java.time.Instant;
import java.time.LocalDateTime;

public record ServiceAppointmentResponse(
        Long id,
        Long userId,
        Long userDeviceId,
        LocalDateTime scheduledAt,
        String issueDescription,
        AppointmentStatus status,
        Instant createdAt
) {

    public static ServiceAppointmentResponse from(ServiceAppointment appointment) {
        return new ServiceAppointmentResponse(
                appointment.getId(),
                appointment.getUserId(),
                appointment.getUserDeviceId(),
                appointment.getScheduledAt(),
                appointment.getIssueDescription(),
                appointment.getStatus(),
                appointment.getCreatedAt()
        );
    }
}
