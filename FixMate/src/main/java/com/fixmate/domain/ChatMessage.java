package com.fixmate.domain;

import java.time.Instant;
import java.util.Objects;

public class ChatMessage {

    private final Long id;
    private final Long sessionId;
    private final MessageSender sender;
    private final String content;
    private final Instant createdAt;

    public ChatMessage(Long id, Long sessionId, MessageSender sender, String content, Instant createdAt) {
        this.id = id;
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId must not be null");
        this.sender = Objects.requireNonNull(sender, "sender must not be null");
        this.content = Objects.requireNonNull(content, "content must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public Long getId() {
        return id;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public MessageSender getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ChatMessage that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(sessionId, that.sessionId)
                && sender == that.sender
                && Objects.equals(content, that.content)
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sessionId, sender, content, createdAt);
    }

    @Override
    public String toString() {
        return "ChatMessage{id=" + id
                + ", sessionId=" + sessionId
                + ", sender=" + sender
                + ", createdAt=" + createdAt + '}';
    }
}
