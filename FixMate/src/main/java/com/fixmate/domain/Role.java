package com.fixmate.domain;

public enum Role {
    USER,
    ADMIN,
    HEAD_ADMIN;

    public boolean isAdminOrHigher() {
        return this == ADMIN || this == HEAD_ADMIN;
    }
}
