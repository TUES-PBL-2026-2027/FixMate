package com.fixmate.presentation;

import com.fixmate.domain.ChatSession;
import com.fixmate.presentation.dto.ChatAskRequest;
import com.fixmate.presentation.dto.ChatMessageResponse;
import com.fixmate.presentation.dto.ChatReplyResponse;
import com.fixmate.presentation.dto.ChatSessionReplyResponse;
import com.fixmate.presentation.dto.ChatSessionResponse;
import com.fixmate.presentation.dto.CreateChatSessionRequest;
import com.fixmate.presentation.dto.SendChatMessageRequest;
import com.fixmate.service.ChatReplyResult;
import com.fixmate.service.ChatService;
import com.fixmate.service.ChatSessionReplyResult;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

    @PostMapping("/sessions")
    public ResponseEntity<ChatSessionResponse> createSession(
            @RequestBody(required = false) CreateChatSessionRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        Long userDeviceId = request != null ? request.userDeviceId() : null;
        String title = request != null ? request.title() : null;

        ChatSession created = chatService.createSession(userDeviceId, title, requesterId);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(ChatSessionResponse.from(created));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ChatSessionResponse>> getMySessions(
            @RequestParam(required = false) Long userDeviceId,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<ChatSession> result = userDeviceId != null
                ? chatService.getUserDeviceSessions(userDeviceId, requesterId)
                : chatService.getUserSessions(requesterId);
        List<ChatSessionResponse> sessions = result.stream()
                .map(ChatSessionResponse::from)
                .toList();
        return ResponseEntity.ok(sessions);
    }

    @GetMapping("/sessions/{id}")
    public ResponseEntity<ChatSessionResponse> getSessionById(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        ChatSession session = chatService.getSessionById(id, requesterId);
        return ResponseEntity.ok(ChatSessionResponse.from(session));
    }

    @GetMapping("/sessions/{id}/messages")
    public ResponseEntity<List<ChatMessageResponse>> getSessionMessages(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<ChatMessageResponse> messages = chatService.getSessionMessages(id, requesterId).stream()
                .map(ChatMessageResponse::from)
                .toList();
        return ResponseEntity.ok(messages);
    }

    @PostMapping("/sessions/{id}/messages")
    public ResponseEntity<ChatSessionReplyResponse> sendMessage(
            @PathVariable Long id,
            @RequestBody SendChatMessageRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        ChatSessionReplyResult result = chatService.sendMessageInSession(id, request.message(), requesterId);
        return ResponseEntity.ok(ChatSessionReplyResponse.from(result));
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> deleteSession(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        chatService.deleteSession(id, requesterId);
        return ResponseEntity.noContent().build();
    }
}
