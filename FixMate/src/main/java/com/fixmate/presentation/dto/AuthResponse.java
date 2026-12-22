package com.fixmate.presentation.dto;

import com.fixmate.service.AuthResult;
import java.time.Instant;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        UserResponse user
) {
    public static final String BEARER_TOKEN_TYPE = "Bearer";

    public static AuthResponse from(AuthResult authResult) {
        return new AuthResponse(
                authResult.accessToken(),
                BEARER_TOKEN_TYPE,
                authResult.expiresAt(),
                UserResponse.from(authResult.user())
        );
    }
}
