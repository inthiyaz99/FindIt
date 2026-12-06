package com.findit.findit.dto;

import com.findit.findit.entity.ItemStatus;
import jakarta.validation.constraints.NotNull;

public record ItemStatusUpdateRequest(
    @NotNull(message = "Target status is required.")
    ItemStatus status
) {}
