package com.fixmate.presentation.dto;

import com.fixmate.service.ChatSessionReplyResult;

public record ChatSessionReplyResponse(
        Long sessionId,
        Long userDeviceId,
        String strategy,
        ChatMessageResponse userMessage,
        ChatMessageResponse aiMessage
) {
    public static ChatSessionReplyResponse from(ChatSessionReplyResult result) {
        return new ChatSessionReplyResponse(
                result.session().getId(),
                result.session().getUserDeviceId(),
                result.strategy(),
                ChatMessageResponse.from(result.userMessage()),
                ChatMessageResponse.from(result.aiMessage())
        );
    }
}
