package com.fixmate.repository.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.ChatSession;
import com.fixmate.domain.Device;
import com.fixmate.domain.MessageSender;
import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.ChatRepository;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class JpaChatRepositoryTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-04-10T10:00:00Z");

    private final ChatRepository chatRepository;
    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;

    @Autowired
    JpaChatRepositoryTest(
            ChatRepository chatRepository,
            UserRepository userRepository,
            DeviceRepository deviceRepository,
            UserDeviceRepository userDeviceRepository
    ) {
        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.userDeviceRepository = userDeviceRepository;
    }

    @Test
    void sessionAndMessages_persistsUpdatesDeviceAndDeletesCleanly() {
        User alice = userRepository.save(new User(null, "alice@example.com", "alice", "hash", Role.USER, FIXED_TIME));
        Device washer = deviceRepository.save(
                new Device(null, "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Manual")
        );
        UserDevice owned = userDeviceRepository.save(new UserDevice(null, alice.getId(), washer, "SN-1", FIXED_TIME));

        ChatSession session = chatRepository.saveSession(
                new ChatSession(null, alice.getId(), null, "General Help", FIXED_TIME)
        );
        assertNotNull(session.getId());
        assertNull(session.getUserDeviceId());

        assertTrue(chatRepository.updateSessionDevice(session.getId(), owned.getId()));
        ChatSession updated = chatRepository.findSessionById(session.getId()).orElseThrow();
        assertEquals(owned.getId(), updated.getUserDeviceId());

        ChatMessage m1 = chatRepository.saveMessage(
                new ChatMessage(null, session.getId(), MessageSender.USER, "Error 4E", FIXED_TIME)
        );
        ChatMessage m2 = chatRepository.saveMessage(
                new ChatMessage(null, session.getId(), MessageSender.AI, "Check water tap.", FIXED_TIME)
        );

        assertEquals(List.of(m1, m2), chatRepository.findMessagesBySessionId(session.getId()));
        assertEquals(List.of(updated), chatRepository.findAllSessionsByUserId(alice.getId()));
        assertEquals(List.of(updated), chatRepository.findAllSessionsByUserDeviceId(owned.getId()));
        assertEquals(List.of(), chatRepository.findAllSessionsByUserDeviceId(owned.getId() + 1));

        assertTrue(chatRepository.deleteSessionById(session.getId()));
        assertTrue(chatRepository.findSessionById(session.getId()).isEmpty());
        assertFalse(chatRepository.deleteSessionById(session.getId()));
    }
}
