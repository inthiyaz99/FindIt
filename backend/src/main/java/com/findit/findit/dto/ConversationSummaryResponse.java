package com.findit.findit.dto;

import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;

import java.time.Instant;

public record ConversationSummaryResponse(
    Long id,
    Long itemId,
    String itemPublicCode,
    String itemTitle,
    ItemType itemType,
    ItemStatus itemStatus,
    String itemImageUrl,
    Long otherUserId,
    String otherUserName,
    String otherUserAvatarUrl,
    String lastMessagePreview,
    Instant lastMessageAt,
    long unreadCount,
    boolean canSendMessage,
    Instant createdAt
) {}
