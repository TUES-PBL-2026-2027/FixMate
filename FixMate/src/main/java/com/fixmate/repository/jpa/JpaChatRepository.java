package com.fixmate.repository.jpa;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.ChatSession;
import com.fixmate.repository.ChatRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaChatRepository implements ChatRepository {

    private final SpringDataChatSessionRepository springDataChatSessionRepository;
    private final SpringDataChatMessageRepository springDataChatMessageRepository;
    private final SpringDataUserRepository springDataUserRepository;
    private final SpringDataUserDeviceRepository springDataUserDeviceRepository;

    public JpaChatRepository(
            SpringDataChatSessionRepository springDataChatSessionRepository,
            SpringDataChatMessageRepository springDataChatMessageRepository,
            SpringDataUserRepository springDataUserRepository,
            SpringDataUserDeviceRepository springDataUserDeviceRepository
    ) {
        this.springDataChatSessionRepository = Objects.requireNonNull(
                springDataChatSessionRepository,
                "springDataChatSessionRepository must not be null"
        );
        this.springDataChatMessageRepository = Objects.requireNonNull(
                springDataChatMessageRepository,
                "springDataChatMessageRepository must not be null"
        );
        this.springDataUserRepository = Objects.requireNonNull(
                springDataUserRepository,
                "springDataUserRepository must not be null"
        );
        this.springDataUserDeviceRepository = Objects.requireNonNull(
                springDataUserDeviceRepository,
                "springDataUserDeviceRepository must not be null"
        );
    }

    @Override
    @Transactional
    public ChatSession saveSession(ChatSession session) {
        Objects.requireNonNull(session, "session must not be null");
        UserEntity userRef = springDataUserRepository.getReferenceById(session.getUserId());
        UserDeviceEntity userDeviceRef = session.getUserDeviceId() != null
                ? springDataUserDeviceRepository.getReferenceById(session.getUserDeviceId())
                : null;

        ChatSessionEntity entity = new ChatSessionEntity(
                session.getId(),
                userRef,
                userDeviceRef,
                session.getTitle(),
                session.getCreatedAt()
        );
        ChatSessionEntity saved = springDataChatSessionRepository.saveAndFlush(entity);
        return new ChatSession(
                saved.getId(),
                session.getUserId(),
                session.getUserDeviceId(),
                saved.getTitle(),
                saved.getCreatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ChatSession> findSessionById(Long sessionId) {
        if (sessionId == null) {
            return Optional.empty();
        }
        return springDataChatSessionRepository.findById(sessionId).map(ChatSessionEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatSession> findAllSessionsByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return springDataChatSessionRepository.findAllByUserIdOrderByIdAsc(userId).stream()
                .map(ChatSessionEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatSession> findAllSessionsByUserDeviceId(Long userDeviceId) {
        if (userDeviceId == null) {
            return List.of();
        }
        return springDataChatSessionRepository.findAllByUserDeviceIdOrderByIdAsc(userDeviceId).stream()
                .map(ChatSessionEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public boolean updateSessionDevice(Long sessionId, Long userDeviceId) {
        if (sessionId == null) {
            return false;
        }
        Optional<ChatSessionEntity> existing = springDataChatSessionRepository.findById(sessionId);
        if (existing.isEmpty()) {
            return false;
        }
        ChatSessionEntity entity = existing.get();
        UserDeviceEntity userDeviceRef = userDeviceId != null
                ? springDataUserDeviceRepository.getReferenceById(userDeviceId)
                : null;
        entity.setUserDevice(userDeviceRef);
        springDataChatSessionRepository.saveAndFlush(entity);
        return true;
    }

    @Override
    @Transactional
    public boolean deleteSessionById(Long sessionId) {
        if (sessionId == null || !springDataChatSessionRepository.existsById(sessionId)) {
            return false;
        }
        springDataChatSessionRepository.deleteById(sessionId);
        return true;
    }

    @Override
    @Transactional
    public ChatMessage saveMessage(ChatMessage message) {
        Objects.requireNonNull(message, "message must not be null");
        ChatSessionEntity sessionRef = springDataChatSessionRepository.getReferenceById(message.getSessionId());
        ChatMessageEntity entity = new ChatMessageEntity(
                message.getId(),
                sessionRef,
                message.getSender(),
                message.getContent(),
                message.getCreatedAt()
        );
        ChatMessageEntity saved = springDataChatMessageRepository.saveAndFlush(entity);
        return new ChatMessage(
                saved.getId(),
                message.getSessionId(),
                saved.getSender(),
                saved.getContent(),
                saved.getCreatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessage> findMessagesBySessionId(Long sessionId) {
        if (sessionId == null) {
            return List.of();
        }
        return springDataChatMessageRepository.findAllBySessionIdOrderByIdAsc(sessionId).stream()
                .map(ChatMessageEntity::toDomain)
                .toList();
    }
}
