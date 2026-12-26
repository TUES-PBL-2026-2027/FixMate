package com.fixmate.presentation;

import com.fixmate.presentation.dto.ChatAskRequest;
import com.fixmate.presentation.dto.ChatReplyResponse;
import com.fixmate.service.ChatReplyResult;
import com.fixmate.service.ChatService;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = Objects.requireNonNull(chatService, "chatService must not be null");
    }

    @PostMapping
    public ResponseEntity<ChatReplyResponse> askAssistant(
            @RequestBody ChatAskRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        ChatReplyResult result = chatService.askAssistant(
                request.userDeviceId(),
                request.message(),
                requesterId
        );
        return ResponseEntity.ok(ChatReplyResponse.from(result));
    }
}
