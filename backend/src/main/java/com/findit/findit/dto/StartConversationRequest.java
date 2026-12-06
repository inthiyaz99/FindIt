package com.findit.findit.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartConversationRequest(
    @NotNull(message = "Item ID is required.")
    Long itemId,

    @Size(max = 2000, message = "Message must not exceed 2000 characters.")
    String initialMessage
) {}
