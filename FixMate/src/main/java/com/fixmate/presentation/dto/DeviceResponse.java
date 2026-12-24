package com.fixmate.presentation.dto;

import com.fixmate.domain.Device;

public record DeviceResponse(
        Long id,
        String name,
        String category,
        String brand,
        String model,
        String manualText
) {
    public static DeviceResponse from(Device device) {
        return new DeviceResponse(
                device.getId(),
                device.getName(),
                device.getCategory(),
                device.getBrand(),
                device.getModel(),
                device.getManualText()
        );
    }
}
