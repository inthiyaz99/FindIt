package com.findit.findit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateClaimRequest(
    @NotNull(message = "Item ID is required.")
    Long itemId,

    @NotBlank(message = "Please provide identifying details to verify ownership.")
    @Size(min = 15, max = 3000, message = "Ownership details must be between 15 and 3000 characters.")
    String ownershipDetails
) {}
