package com.fixmate.presentation.dto;

public record DeviceRequest(
        String name,
        String category,
        String brand,
        String model,
        String manualText
) {
}
