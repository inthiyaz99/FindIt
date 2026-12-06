package com.findit.findit.dto;

import com.findit.findit.entity.Message;

import java.time.Instant;

public record MessageResponse(
    Long id,
    Long conversationId,
    Long senderId,
    String senderName,
    String content,
    boolean read,
    Instant readAt,
    Instant createdAt
) {
    public static MessageResponse from(Message message) {
        return new MessageResponse(
            message.getId(),
            message.getConversation().getId(),
            message.getSender().getId(),
            message.getSender().getFullName(),
            message.getContent(),
            message.isRead(),
            message.getReadAt(),
            message.getCreatedAt()
        );
    }
}
