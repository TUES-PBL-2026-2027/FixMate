package com.fixmate.service.exception;

import java.time.LocalDateTime;

public class AppointmentSlotUnavailableException extends RuntimeException {

    public AppointmentSlotUnavailableException(LocalDateTime scheduledAt) {
        super("Service slot at " + scheduledAt + " is already booked");
    }
}
