package com.findit.findit.dto;

import com.findit.findit.entity.ItemCategory;
import com.findit.findit.entity.ItemType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ItemRequest(
    @NotNull(message = "Item type (LOST or FOUND) is required.")
    ItemType type,

    @NotBlank(message = "Item name is required.")
    @Size(min = 2, max = 150, message = "Item name must be between 2 and 150 characters.")
    String title,

    @NotNull(message = "Category is required.")
    ItemCategory category,

    @NotBlank(message = "Description is required.")
    @Size(min = 10, max = 3000, message = "Description must be between 10 and 3000 characters.")
    String description,

    @Size(max = 1000, message = "Private verification note must not exceed 1000 characters.")
    String privateVerificationNote,

    @NotBlank(message = "Location is required.")
    @Size(min = 2, max = 200, message = "Location must be between 2 and 200 characters.")
    String location,

    @NotNull(message = "Date is required.")
    @PastOrPresent(message = "Date lost or found cannot be in the future.")
    LocalDate incidentDate
) {}
