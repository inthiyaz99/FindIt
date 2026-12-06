package com.findit.findit.controller;

import com.findit.findit.dto.*;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.service.MessagingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
public class MessagingController {

    private final MessagingService messagingService;
    private final SecurityUtils securityUtils;

    public MessagingController(MessagingService messagingService, SecurityUtils securityUtils) {
        this.messagingService = messagingService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ConversationDetailResponse> startOrGetConversation(
            @Valid @RequestBody StartConversationRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(messagingService.startOrGetConversation(userId, request));
    }

    @GetMapping
    public ResponseEntity<List<ConversationSummaryResponse>> getMyConversations() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(messagingService.getMyConversations(userId));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(Map.of("unreadCount", messagingService.getUnreadCount(userId)));
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<ConversationDetailResponse> getConversationMessages(@PathVariable Long id) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(messagingService.getConversationDetail(id, userId));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody SendMessageRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(messagingService.sendMessage(id, userId, request.content()));
    }

    @MessageMapping("/conversations/{id}/send")
    public void sendViaWebSocket(
            @DestinationVariable Long id,
            @Valid @Payload SendMessageRequest request,
            Principal principal) {
        if (principal == null) {
            return;
        }
        Long senderId = Long.parseLong(principal.getName());
        messagingService.sendMessage(id, senderId, request.content());
    }
}
