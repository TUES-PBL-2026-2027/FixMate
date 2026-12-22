package com.fixmate.presentation.dto;

public record LoginRequest(
        String email,
        String password
) {
}
