package com.fixmate.service.exception;

public class DeviceInUseException extends RuntimeException {

    public DeviceInUseException(Long id) {
        super("Device with id " + id + " cannot be deleted because users currently have it in their list");
    }
}
