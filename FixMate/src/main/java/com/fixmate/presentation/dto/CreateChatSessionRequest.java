package com.fixmate.presentation.dto;

public record CreateChatSessionRequest(
        Long userDeviceId,
        String title
) {
}
