package com.fixmate.repository.jpa;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.MessageSender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "chat_messages")
public class ChatMessageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ChatSessionEntity session;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender", nullable = false, length = 20)
    private MessageSender sender;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ChatMessageEntity() {
        // Required by JPA/Hibernate to instantiate entities via reflection.
    }

    public ChatMessageEntity(
            Long id,
            ChatSessionEntity session,
            MessageSender sender,
            String content,
            Instant createdAt
    ) {
        this.id = id;
        this.session = session;
        this.sender = sender;
        this.content = content;
        this.createdAt = createdAt;
    }

    public ChatMessage toDomain() {
        return new ChatMessage(id, session.getId(), sender, content, createdAt);
    }

    public Long getId() {
        return id;
    }

    public ChatSessionEntity getSession() {
        return session;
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
}
