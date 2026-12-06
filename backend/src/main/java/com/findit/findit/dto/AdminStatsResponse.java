package com.findit.findit.dto;

public record AdminStatsResponse(
    long totalUsers,
    long activeUsers,
    long suspendedUsers,
    long totalLostItems,
    long totalFoundItems,
    long activeListings,
    long pendingReviewListings,
    long rejectedListings,
    long completedReturns,
    long pendingClaims,
    long moreInfoClaims,
    long approvedClaims,
    long rejectedClaims,
    long completedClaims,
    long openReports,
    long totalReports
) {}
