package com.fixmate.repository;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.ChatSession;
import java.util.List;
import java.util.Optional;

public interface ChatRepository {

    ChatSession saveSession(ChatSession session);

    Optional<ChatSession> findSessionById(Long sessionId);

    List<ChatSession> findAllSessionsByUserId(Long userId);

    List<ChatSession> findAllSessionsByUserDeviceId(Long userDeviceId);

    boolean updateSessionDevice(Long sessionId, Long userDeviceId);

    boolean deleteSessionById(Long sessionId);

    ChatMessage saveMessage(ChatMessage message);

    List<ChatMessage> findMessagesBySessionId(Long sessionId);
}
