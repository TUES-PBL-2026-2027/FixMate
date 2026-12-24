package com.fixmate.presentation.dto;

import com.fixmate.domain.UserDevice;
import java.time.Instant;

public record UserDeviceResponse(
        Long id,
        Long userId,
        DeviceResponse device,
        String serialNumber,
        Instant createdAt
) {
    public static UserDeviceResponse from(UserDevice userDevice) {
        return new UserDeviceResponse(
                userDevice.getId(),
                userDevice.getUserId(),
                DeviceResponse.from(userDevice.getDevice()),
                userDevice.getSerialNumber(),
                userDevice.getCreatedAt()
        );
    }
}
