package com.fixmate.service;

import java.time.Instant;
import java.util.Objects;

public record ChatReplyResult(String reply, String strategy, Instant timestamp) {

    public ChatReplyResult {
        Objects.requireNonNull(reply, "reply must not be null");
        Objects.requireNonNull(strategy, "strategy must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
    }
}
