package com.fixmate.presentation.dto;

public record ChatAskRequest(
        Long userDeviceId,
        String message
) {
}
