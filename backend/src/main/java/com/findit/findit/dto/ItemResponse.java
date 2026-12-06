package com.findit.findit.dto;

import com.findit.findit.entity.Item;
import com.findit.findit.entity.ItemCategory;
import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;

import java.time.Instant;
import java.time.LocalDate;

public record ItemResponse(
    Long id,
    String publicCode,
    ItemType type,
    String title,
    ItemCategory category,
    String description,
    String privateVerificationNote,
    String location,
    LocalDate incidentDate,
    String imageUrl,
    ItemStatus status,
    String moderationNote,
    Long reporterId,
    String reporterName,
    String reporterAvatarUrl,
    Instant createdAt,
    Instant updatedAt
) {
    public static ItemResponse from(Item item, boolean includePrivateDetails) {
        return new ItemResponse(
            item.getId(),
            item.getPublicCode(),
            item.getType(),
            item.getTitle(),
            item.getCategory(),
            item.getDescription(),
            includePrivateDetails ? item.getPrivateVerificationNote() : null,
            item.getLocation(),
            item.getIncidentDate(),
            item.getImageUrl(),
            item.getStatus(),
            includePrivateDetails ? item.getModerationNote() : null,
            item.getReporter().getId(),
            item.getReporter().getFullName(),
            item.getReporter().getProfileImageUrl(),
            item.getCreatedAt(),
            item.getUpdatedAt()
        );
    }
}
