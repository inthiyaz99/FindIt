package com.findit.findit.service;

import com.findit.findit.dto.ContentReportResponse;
import com.findit.findit.dto.CreateContentReportRequest;
import com.findit.findit.entity.*;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.ResourceNotFoundException;
import com.findit.findit.repository.ContentReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ContentReportService {

    private final ContentReportRepository contentReportRepository;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final UserService userService;
    private final AuditService auditService;

    public ContentReportService(
            ContentReportRepository contentReportRepository,
            ItemService itemService,
            ClaimService claimService,
            UserService userService,
            AuditService auditService) {
        this.contentReportRepository = contentReportRepository;
        this.itemService = itemService;
        this.claimService = claimService;
        this.userService = userService;
        this.auditService = auditService;
    }

    @Transactional
    public ContentReportResponse createReport(Long reporterId, CreateContentReportRequest request) {
        if (request.itemId() == null && request.claimId() == null) {
            throw new BadRequestException("Please specify an item or claim to report.");
        }

        User reporter = userService.getUserEntity(reporterId);
        ContentReport report = new ContentReport();
        report.setReporter(reporter);
        report.setReason(request.reason().trim());
        report.setDetails(StringUtils.hasText(request.details()) ? request.details().trim() : null);
        report.setStatus(ReportStatus.OPEN);

        if (request.itemId() != null) {
            Item item = itemService.getItemEntity(request.itemId());
            report.setItem(item);
        }
        if (request.claimId() != null) {
            Claim claim = claimService.getClaimEntity(request.claimId());
            report.setClaim(claim);
            if (report.getItem() == null) {
                report.setItem(claim.getItem());
            }
        }

        ContentReport saved = contentReportRepository.save(report);
        auditService.record(AuditEntityType.REPORT, saved.getId(), "REPORT_CREATED",
                null, ReportStatus.OPEN.name(), reporterId, saved.getReason());
        return ContentReportResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ContentReport getReportEntity(Long id) {
        return contentReportRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Content report not found."));
    }
}
