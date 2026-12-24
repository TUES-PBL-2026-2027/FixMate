package com.fixmate.presentation.dto;

import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import java.time.Instant;

public record UserResponse(
        Long id,
        String email,
        String username,
        Role role,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
