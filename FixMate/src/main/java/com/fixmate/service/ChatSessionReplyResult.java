package com.fixmate.service;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.ChatSession;
import java.util.Objects;

public record ChatSessionReplyResult(
        ChatSession session,
        ChatMessage userMessage,
        ChatMessage aiMessage,
        String strategy
) {
    public ChatSessionReplyResult {
        Objects.requireNonNull(session, "session must not be null");
        Objects.requireNonNull(userMessage, "userMessage must not be null");
        Objects.requireNonNull(aiMessage, "aiMessage must not be null");
        Objects.requireNonNull(strategy, "strategy must not be null");
    }
}
