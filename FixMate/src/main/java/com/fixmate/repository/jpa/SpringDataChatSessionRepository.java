package com.fixmate.repository.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataChatSessionRepository extends JpaRepository<ChatSessionEntity, Long> {

    List<ChatSessionEntity> findAllByUserIdOrderByIdAsc(Long userId);

    List<ChatSessionEntity> findAllByUserDeviceIdOrderByIdAsc(Long userDeviceId);
}
