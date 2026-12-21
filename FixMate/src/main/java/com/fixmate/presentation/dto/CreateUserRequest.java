package com.fixmate.presentation.dto;

public record CreateUserRequest(
        String email,
        String username,
        String password
) {
}
