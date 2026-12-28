package com.fixmate.service.exception;

public class AppointmentNotFoundException extends RuntimeException {

    public AppointmentNotFoundException(Long appointmentId) {
        super("Service appointment with id " + appointmentId + " was not found");
    }
}
