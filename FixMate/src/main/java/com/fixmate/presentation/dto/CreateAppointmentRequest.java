package com.fixmate.presentation.dto;

import java.time.LocalDateTime;

public record CreateAppointmentRequest(
        Long userDeviceId,
        LocalDateTime scheduledAt,
        String issueDescription
) {
}
