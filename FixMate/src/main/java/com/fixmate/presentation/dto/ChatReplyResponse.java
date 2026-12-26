package com.fixmate.presentation.dto;

import com.fixmate.service.ChatReplyResult;
import java.time.Instant;

public record ChatReplyResponse(
        String reply,
        String strategy,
        Instant timestamp
) {
    public static ChatReplyResponse from(ChatReplyResult result) {
        return new ChatReplyResponse(
                result.reply(),
                result.strategy(),
                result.timestamp()
        );
    }
}
