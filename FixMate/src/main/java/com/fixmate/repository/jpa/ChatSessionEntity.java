package com.fixmate.repository.jpa;

import com.fixmate.domain.ChatSession;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "chat_sessions")
public class ChatSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_device_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private UserDeviceEntity userDevice;

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    private String title;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ChatSessionEntity() {
        // Required by JPA/Hibernate to instantiate entities via reflection.
    }

    public ChatSessionEntity(Long id, UserEntity user, UserDeviceEntity userDevice, String title, Instant createdAt) {
        this.id = id;
        this.user = user;
        this.userDevice = userDevice;
        this.title = title;
        this.createdAt = createdAt;
    }

    public ChatSession toDomain() {
        Long deviceId = userDevice != null ? userDevice.getId() : null;
        return new ChatSession(id, user.getId(), deviceId, title, createdAt);
    }

    public void setUserDevice(UserDeviceEntity userDevice) {
        this.userDevice = userDevice;
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public UserDeviceEntity getUserDevice() {
        return userDevice;
    }

    public String getTitle() {
        return title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
