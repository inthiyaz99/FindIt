package com.findit.findit.dto;

import java.util.List;

public record ConversationDetailResponse(
    ConversationSummaryResponse conversation,
    List<MessageResponse> messages
) {}
