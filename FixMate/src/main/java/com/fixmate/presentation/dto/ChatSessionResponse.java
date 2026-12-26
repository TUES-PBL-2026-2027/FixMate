package com.fixmate.presentation.dto;

import com.fixmate.domain.ChatSession;
import java.time.Instant;

public record ChatSessionResponse(
        Long id,
        Long userId,
        Long userDeviceId,
        String title,
        Instant createdAt
) {
    public static ChatSessionResponse from(ChatSession session) {
        return new ChatSessionResponse(
                session.getId(),
                session.getUserId(),
                session.getUserDeviceId(),
                session.getTitle(),
                session.getCreatedAt()
        );
    }
}
