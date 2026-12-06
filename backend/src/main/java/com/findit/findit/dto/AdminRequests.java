package com.findit.findit.dto;

import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ReportStatus;
import com.findit.findit.entity.UserStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AdminRequests {
    private AdminRequests() {}

    public record UpdateUserStatusRequest(
        @NotNull(message = "User status is required.")
        UserStatus status
    ) {}

    public record ModerateItemRequest(
        @NotNull(message = "Target item status is required.")
        ItemStatus status,

        @Size(max = 500, message = "Moderation note must not exceed 500 characters.")
        String moderationNote
    ) {}

    public record ResolveReportRequest(
        @NotNull(message = "Target report status is required.")
        ReportStatus status,

        @Size(max = 500, message = "Admin notes must not exceed 500 characters.")
        String adminNotes,

        boolean rejectItem
    ) {}
}
