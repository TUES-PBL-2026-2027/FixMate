package com.fixmate.service.exception;

public class UserDeviceNotFoundException extends RuntimeException {

    public UserDeviceNotFoundException(Long id) {
        super("User device with id " + id + " was not found");
    }
}
