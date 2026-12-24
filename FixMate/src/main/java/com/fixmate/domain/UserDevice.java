package com.fixmate.domain;

import java.time.Instant;
import java.util.Objects;

public class UserDevice {

    private final Long id;
    private final Long userId;
    private final Device device;
    private final String serialNumber;
    private final Instant createdAt;

    public UserDevice(Long id, Long userId, Device device, String serialNumber, Instant createdAt) {
        this.id = id;
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.device = Objects.requireNonNull(device, "device must not be null");
        this.serialNumber = serialNumber;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Device getDevice() {
        return device;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UserDevice that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(userId, that.userId)
                && Objects.equals(device, that.device)
                && Objects.equals(serialNumber, that.serialNumber)
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, userId, device, serialNumber, createdAt);
    }

    @Override
    public String toString() {
        return "UserDevice{id=" + id
                + ", userId=" + userId
                + ", deviceId=" + device.getId()
                + ", serialNumber='" + serialNumber + '\''
                + ", createdAt=" + createdAt + '}';
    }
}
