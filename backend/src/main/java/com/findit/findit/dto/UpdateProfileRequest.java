package com.findit.findit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
    String fullName,

    @Size(max = 30, message = "Phone number must not exceed 30 characters.")
    @Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,30}$", message = "Please enter a valid phone number.")
    String phoneNumber
) {}
