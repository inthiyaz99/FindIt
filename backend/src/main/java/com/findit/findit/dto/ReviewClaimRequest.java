package com.findit.findit.dto;

import com.findit.findit.entity.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewClaimRequest(
    @NotNull(message = "Target claim decision status is required.")
    ClaimStatus status,

    @Size(max = 1000, message = "Note or reason must not exceed 1000 characters.")
    String reasonOrNote
) {}
