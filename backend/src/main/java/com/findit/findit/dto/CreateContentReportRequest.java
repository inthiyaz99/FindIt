package com.findit.findit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateContentReportRequest(
    Long itemId,
    Long claimId,

    @NotBlank(message = "Please specify a reason for this report.")
    @Size(min = 3, max = 150, message = "Reason must be between 3 and 150 characters.")
    String reason,

    @Size(max = 2000, message = "Details must not exceed 2000 characters.")
    String details
) {}
