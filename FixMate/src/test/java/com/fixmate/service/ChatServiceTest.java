package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Device;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.gateway.MockAiStrategy;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidChatInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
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
    void askAssistant_adminsCannotUseChat_throwsForbiddenException() {
        User headAdmin = createHeadAdmin();
        User admin = userService.createAdmin("admin1@fixmate.local", "admin1", "StrongPass1!", headAdmin.getId());

        assertThrows(ForbiddenException.class, () -> chatService.askAssistant(null, "Help me", headAdmin.getId()));
        assertThrows(ForbiddenException.class, () -> chatService.askAssistant(null, "Help me", admin.getId()));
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

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPass1!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }
}
