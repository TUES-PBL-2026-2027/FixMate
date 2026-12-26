package com.fixmate.domain;

import java.time.Instant;
import java.util.Objects;

public class ChatSession {

    private final Long id;
    private final Long userId;
    private final Long userDeviceId;
    private final String title;
    private final Instant createdAt;

    public ChatSession(Long id, Long userId, Long userDeviceId, String title, Instant createdAt) {
        this.id = id;
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.userDeviceId = userDeviceId;
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getUserDeviceId() {
        return userDeviceId;
    }

    public String getTitle() {
        return title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ChatSession that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(userId, that.userId)
                && Objects.equals(userDeviceId, that.userDeviceId)
                && Objects.equals(title, that.title)
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, userId, userDeviceId, title, createdAt);
    }

    @Override
    public String toString() {
        return "ChatSession{id=" + id
                + ", userId=" + userId
                + ", userDeviceId=" + userDeviceId
                + ", title='" + title + '\''
                + ", createdAt=" + createdAt + '}';
    }
}
