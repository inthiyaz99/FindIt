package com.findit.findit.dto;

import com.findit.findit.entity.Claim;
import com.findit.findit.entity.ClaimStatus;
import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;

import java.time.Instant;

public record ClaimResponse(
    Long id,
    Long itemId,
    String itemPublicCode,
    String itemTitle,
    ItemType itemType,
    ItemStatus itemStatus,
    String itemImageUrl,
    Long itemOwnerId,
    String itemOwnerName,
    Long claimantId,
    String claimantName,
    String ownershipDetails,
    String additionalInfoRequest,
    String additionalInfoResponse,
    String rejectionReason,
    ClaimStatus status,
    String reviewedByName,
    Instant reviewedAt,
    Instant completedAt,
    Instant createdAt,
    Instant updatedAt
) {
    public static ClaimResponse from(Claim claim) {
        return new ClaimResponse(
            claim.getId(),
            claim.getItem().getId(),
            claim.getItem().getPublicCode(),
            claim.getItem().getTitle(),
            claim.getItem().getType(),
            claim.getItem().getStatus(),
            claim.getItem().getImageUrl(),
            claim.getItem().getReporter().getId(),
            claim.getItem().getReporter().getFullName(),
            claim.getClaimant().getId(),
            claim.getClaimant().getFullName(),
            claim.getOwnershipDetails(),
            claim.getAdditionalInfoRequest(),
            claim.getAdditionalInfoResponse(),
            claim.getRejectionReason(),
            claim.getStatus(),
            claim.getReviewedBy() != null ? claim.getReviewedBy().getFullName() : null,
            claim.getReviewedAt(),
            claim.getCompletedAt(),
            claim.getCreatedAt(),
            claim.getUpdatedAt()
        );
    }
}
