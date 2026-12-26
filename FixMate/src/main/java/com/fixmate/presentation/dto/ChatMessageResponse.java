package com.fixmate.presentation.dto;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.MessageSender;
import java.time.Instant;

public record ChatMessageResponse(
        Long id,
        Long sessionId,
        MessageSender sender,
        String content,
        Instant createdAt
) {
    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getSessionId(),
                message.getSender(),
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
