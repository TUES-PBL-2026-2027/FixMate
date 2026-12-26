package com.fixmate.gateway;

import com.fixmate.domain.MessageSender;
import java.util.List;
import java.util.Objects;

public record AiConversationContext(
        Long userId,
        Long sessionId,
        Long userDeviceId,
        String systemPrompt,
        List<AiTurn> history
) {

    public AiConversationContext {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(systemPrompt, "systemPrompt must not be null");
        Objects.requireNonNull(history, "history must not be null");
        history = List.copyOf(history);
    }

    public AiConversationContext(Long userId, Long userDeviceId, String systemPrompt, List<AiTurn> history) {
        this(userId, null, userDeviceId, systemPrompt, history);
    }

    public String latestUserMessage() {
        for (int i = history.size() - 1; i >= 0; i--) {
            AiTurn turn = history.get(i);
            if (turn.sender() == MessageSender.USER) {
                return turn.content();
            }
        }
        return "";
    }
}
