package com.fixmate.service.exception;

public class DuplicateDeviceException extends RuntimeException {

    public DuplicateDeviceException(String brand, String model) {
        super("A device with brand '" + brand + "' and model '" + model + "' already exists");
    }
}
