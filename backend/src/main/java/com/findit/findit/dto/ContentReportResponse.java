package com.findit.findit.dto;

import com.findit.findit.entity.ContentReport;
import com.findit.findit.entity.ReportStatus;

import java.time.Instant;

public record ContentReportResponse(
    Long id,
    Long itemId,
    String itemPublicCode,
    String itemTitle,
    Long claimId,
    Long reporterId,
    String reporterName,
    String reason,
    String details,
    ReportStatus status,
    String adminNotes,
    String resolvedByName,
    Instant resolvedAt,
    Instant createdAt
) {
    public static ContentReportResponse from(ContentReport report) {
        return new ContentReportResponse(
            report.getId(),
            report.getItem() != null ? report.getItem().getId() : null,
            report.getItem() != null ? report.getItem().getPublicCode() : null,
            report.getItem() != null ? report.getItem().getTitle() : null,
            report.getClaim() != null ? report.getClaim().getId() : null,
            report.getReporter().getId(),
            report.getReporter().getFullName(),
            report.getReason(),
            report.getDetails(),
            report.getStatus(),
            report.getAdminNotes(),
            report.getResolvedBy() != null ? report.getResolvedBy().getFullName() : null,
            report.getResolvedAt(),
            report.getCreatedAt()
        );
    }
}
