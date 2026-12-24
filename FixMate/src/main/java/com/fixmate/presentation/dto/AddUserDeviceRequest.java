package com.fixmate.presentation.dto;

public record AddUserDeviceRequest(
        Long deviceId,
        String serialNumber
) {
}
