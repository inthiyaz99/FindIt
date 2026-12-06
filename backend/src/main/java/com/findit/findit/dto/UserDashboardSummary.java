package com.findit.findit.dto;

public record UserDashboardSummary(
    long lostItemsCount,
    long foundItemsCount,
    long activeItemsCount,
    long returnedItemsCount,
    long submittedClaimsCount,
    long receivedClaimsCount,
    long conversationsCount,
    long unreadMessagesCount
) {}
