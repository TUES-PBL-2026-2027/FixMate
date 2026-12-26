package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.ChatMessage;
import com.fixmate.domain.ChatSession;
import com.fixmate.domain.Device;
import com.fixmate.domain.MessageSender;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.gateway.MockAiStrategy;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.ChatSessionNotFoundException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidChatInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ChatServiceTest {

    private final ChatService chatService;
    private final UserService userService;
    private final DeviceService deviceService;
    private final UserRepository userRepository;

    @Autowired
    ChatServiceTest(
            ChatService chatService,
            UserService userService,
            DeviceService deviceService,
            UserRepository userRepository
    ) {
        this.chatService = chatService;
        this.userService = userService;
        this.deviceService = deviceService;
        this.userRepository = userRepository;
    }

    @Test
    void askAssistant_standardUserWithOwnedDevice_returnsDiagnosticReply() {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        Device washer = deviceService.createDevice(
                "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Error 4E: check water valve.", headAdmin.getId()
        );
        UserDevice owned = deviceService.addDeviceToUserList(washer.getId(), "SN-100", alice.getId());

        ChatReplyResult result = chatService.askAssistant(owned.getId(), "Shows error 4E", alice.getId());

        assertEquals(MockAiStrategy.STRATEGY_NAME, result.strategy());
        assertTrue(result.reply().contains("Hi alice!"));
        assertTrue(result.reply().contains("Error 4E: check water valve."));
    }

    @Test
    void chatSessionLifecycle_createsSendsMessagesStoresHistoryAndDeletes() {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");
        Device washer = deviceService.createDevice(
                "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Error 4E: check water valve.", headAdmin.getId()
        );
        UserDevice owned = deviceService.addDeviceToUserList(washer.getId(), "SN-100", alice.getId());

        ChatSession session = chatService.createSession(owned.getId(), null, alice.getId());
        assertNotNull(session.getId());
        assertEquals("Samsung EcoBubble", session.getTitle());
        assertEquals(List.of(session), chatService.getUserSessions(alice.getId()));

        ChatSessionReplyResult turn1 = chatService.sendMessageInSession(
                session.getId(), "Shows error 4E", alice.getId()
        );
        assertEquals(MessageSender.USER, turn1.userMessage().getSender());
        assertEquals(MessageSender.AI, turn1.aiMessage().getSender());
        assertTrue(turn1.aiMessage().getContent().contains("Error 4E: check water valve."));

        List<ChatMessage> history = chatService.getSessionMessages(session.getId(), alice.getId());
        assertEquals(2, history.size());

        assertThrows(ForbiddenException.class, () -> chatService.getSessionById(session.getId(), bob.getId()));
        assertThrows(ForbiddenException.class, () -> chatService.deleteSession(session.getId(), bob.getId()));

        chatService.deleteSession(session.getId(), alice.getId());
        assertThrows(ChatSessionNotFoundException.class, () -> chatService.getSessionById(session.getId(), alice.getId()));
    }

    @Test
    void askAssistant_adminsCannotUseChat_throwsForbiddenException() {
        User headAdmin = createHeadAdmin();
        User admin = userService.createAdmin("admin1@fixmate.local", "admin1", "StrongPass1!", headAdmin.getId());

        assertThrows(ForbiddenException.class, () -> chatService.askAssistant(null, "Help me", headAdmin.getId()));
        assertThrows(ForbiddenException.class, () -> chatService.askAssistant(null, "Help me", admin.getId()));
        assertThrows(ForbiddenException.class, () -> chatService.createSession(null, "Test", headAdmin.getId()));
    }

    @Test
    void askAssistant_blankOrTooLongMessage_throwsInvalidChatInputException() {
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        String tooLong = "a".repeat(ChatService.MAX_MESSAGE_LENGTH + 1);

        assertThrows(InvalidChatInputException.class, () -> chatService.askAssistant(null, "   ", alice.getId()));
        assertThrows(InvalidChatInputException.class, () -> chatService.askAssistant(null, tooLong, alice.getId()));
    }

    @Test
    void askAssistant_otherUsersDeviceOrMissingDevice_throwsExpectedException() {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");
        Device washer = deviceService.createDevice("Washer", "Laundry", "LG", "F4V", "Manual", headAdmin.getId());
        UserDevice aliceDevice = deviceService.addDeviceToUserList(washer.getId(), null, alice.getId());

        assertThrows(ForbiddenException.class, () -> chatService.askAssistant(aliceDevice.getId(), "Help", bob.getId()));
        assertThrows(UserDeviceNotFoundException.class, () -> chatService.askAssistant(99999L, "Help", bob.getId()));
    }

    @Test
    void getUserDeviceSessions_returnsOnlySessionsForThatDeviceAndEnforcesOwnership() {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");
        Device washer = deviceService.createDevice("Washer", "Laundry", "LG", "F4V", "Manual", headAdmin.getId());
        Device dryer = deviceService.createDevice("Dryer", "Laundry", "Bosch", "WTW85", "Manual", headAdmin.getId());
        UserDevice aliceWasher = deviceService.addDeviceToUserList(washer.getId(), "SN-1", alice.getId());
        UserDevice aliceDryer = deviceService.addDeviceToUserList(dryer.getId(), "SN-2", alice.getId());

        ChatSession washerSession = chatService.createSession(aliceWasher.getId(), "Washer help", alice.getId());
        chatService.createSession(aliceDryer.getId(), "Dryer help", alice.getId());
        chatService.createSession(null, "General help", alice.getId());

        assertEquals(List.of(washerSession), chatService.getUserDeviceSessions(aliceWasher.getId(), alice.getId()));
        assertThrows(ForbiddenException.class, () -> chatService.getUserDeviceSessions(aliceWasher.getId(), bob.getId()));
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPass1!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }
}
