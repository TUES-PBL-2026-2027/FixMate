package com.fixmate.service;

import com.fixmate.domain.User;
import java.time.Instant;
import java.util.Objects;

public record AuthResult(String accessToken, Instant expiresAt, User user) {

    public AuthResult {
        Objects.requireNonNull(accessToken, "accessToken must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        Objects.requireNonNull(user, "user must not be null");
    }
}
