package com.fixmate.service.exception;

public class DeviceNotFoundException extends RuntimeException {

    public DeviceNotFoundException(Long id) {
        super("Device with id " + id + " was not found");
    }
}
