package com.fixmate.service;

import com.fixmate.domain.MessageSender;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.gateway.AiClientStrategy;
import com.fixmate.gateway.AiConversationContext;
import com.fixmate.gateway.AiTurn;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidChatInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    public static final int MAX_MESSAGE_LENGTH = 4000;

    private static final String BASE_SYSTEM_PROMPT =
            "You are FixMate, a helpful AI diagnostic assistant for home and electronic devices. "
                    + "Use your available tools to look up the user's name, their registered devices, device manuals, "
                    + "and service booking links before giving troubleshooting steps. "
                    + "Keep instructions clear, practical, and safety-conscious.";

    private final AiClientStrategy aiClientStrategy;
    private final UserService userService;
    private final UserDeviceRepository userDeviceRepository;
    private final Clock clock;

    public ChatService(
            AiClientStrategy aiClientStrategy,
            UserService userService,
            UserDeviceRepository userDeviceRepository,
            Clock clock
    ) {
        this.aiClientStrategy = Objects.requireNonNull(aiClientStrategy, "aiClientStrategy must not be null");
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
        this.userDeviceRepository = Objects.requireNonNull(userDeviceRepository, "userDeviceRepository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public ChatReplyResult askAssistant(Long userDeviceId, String message, Long requesterId) {
        User user = userService.requireStandardUser(requesterId);
        String validMessage = validateMessage(message);

        if (userDeviceId != null) {
            verifyOwnedUserDevice(userDeviceId, user.getId());
        }

        AiConversationContext context = new AiConversationContext(
                user.getId(),
                userDeviceId,
                buildSystemPrompt(userDeviceId),
                List.of(new AiTurn(MessageSender.USER, validMessage))
        );

        String reply = aiClientStrategy.generateReply(context);
        return new ChatReplyResult(reply, aiClientStrategy.strategyName(), Instant.now(clock));
    }

    private void verifyOwnedUserDevice(Long userDeviceId, Long userId) {
        if (userDeviceId <= 0) {
            throw new InvalidChatInputException("User device id must be a positive number");
        }
        UserDevice userDevice = userDeviceRepository.findById(userDeviceId)
                .orElseThrow(() -> new UserDeviceNotFoundException(userDeviceId));
        if (!userDevice.getUserId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to chat about this device");
        }
    }

    private String validateMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new InvalidChatInputException("Message must not be blank");
        }
        String trimmed = message.trim();
        if (trimmed.length() > MAX_MESSAGE_LENGTH) {
            throw new InvalidChatInputException("Message must be at most " + MAX_MESSAGE_LENGTH + " characters");
        }
        return trimmed;
    }

    private String buildSystemPrompt(Long userDeviceId) {
        if (userDeviceId == null) {
            return BASE_SYSTEM_PROMPT;
        }
        return BASE_SYSTEM_PROMPT
                + " The user selected their personal device with userDeviceId=" + userDeviceId
                + ". Call get_device_manual with this userDeviceId when relevant.";
    }
}
