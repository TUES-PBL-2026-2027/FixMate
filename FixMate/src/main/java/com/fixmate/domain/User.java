package com.fixmate.domain;

import java.time.Instant;
import java.util.Objects;

public class User {

    private final Long id;
    private final String email;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final Instant createdAt;

    public User(Long id, String email, String username, String passwordHash, Role role, Instant createdAt) {
        this.id = id;
        this.email = Objects.requireNonNull(email, "email must not be null");
        this.username = Objects.requireNonNull(username, "username must not be null");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public User withRole(Role newRole) {
        return new User(this.id, this.email, this.username, this.passwordHash, newRole, this.createdAt);
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof User that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(email, that.email)
                && Objects.equals(username, that.username)
                && Objects.equals(passwordHash, that.passwordHash)
                && role == that.role
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email, username, passwordHash, role, createdAt);
    }

    @Override
    public String toString() {
        // Password hash is intentionally omitted so credentials never leak into logs.
        return "User{id=" + id
                + ", email='" + email + '\''
                + ", username='" + username + '\''
                + ", role=" + role
                + ", createdAt=" + createdAt + '}';
    }
}
