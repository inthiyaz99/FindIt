package com.findit.findit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimMoreInfoRequest(
    @NotBlank(message = "Please provide the requested additional information.")
    @Size(min = 5, max = 3000, message = "Response must be between 5 and 3000 characters.")
    String additionalInfoResponse
) {}
