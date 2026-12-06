package com.findit.findit.service;

import com.findit.findit.dto.*;
import com.findit.findit.entity.*;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final ClaimRepository claimRepository;
    private final ContentReportRepository contentReportRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserService userService;
    private final ItemService itemService;
    private final ContentReportService contentReportService;
    private final AuditService auditService;

    public AdminService(
            UserRepository userRepository,
            ItemRepository itemRepository,
            ClaimRepository claimRepository,
            ContentReportRepository contentReportRepository,
            AuditLogRepository auditLogRepository,
            UserService userService,
            ItemService itemService,
            ContentReportService contentReportService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
        this.contentReportRepository = contentReportRepository;
        this.auditLogRepository = auditLogRepository;
        this.userService = userService;
        this.itemService = itemService;
        this.contentReportService = contentReportService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getPlatformStats() {
        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.countByStatus(UserStatus.ACTIVE),
                userRepository.countByStatus(UserStatus.SUSPENDED),
                itemRepository.countByType(ItemType.LOST),
                itemRepository.countByType(ItemType.FOUND),
                itemRepository.countByStatus(ItemStatus.ACTIVE),
                itemRepository.countByStatus(ItemStatus.PENDING_REVIEW),
                itemRepository.countByStatus(ItemStatus.REJECTED),
                itemRepository.countByStatus(ItemStatus.RETURNED),
                claimRepository.countByStatus(ClaimStatus.PENDING),
                claimRepository.countByStatus(ClaimStatus.MORE_INFORMATION_REQUIRED),
                claimRepository.countByStatus(ClaimStatus.APPROVED),
                claimRepository.countByStatus(ClaimStatus.REJECTED),
                claimRepository.countByStatus(ClaimStatus.COMPLETED),
                contentReportRepository.countByStatus(ReportStatus.OPEN),
                contentReportRepository.count()
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserProfileResponse> listUsers(String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> users = StringUtils.hasText(q)
                ? userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : userRepository.findAll(pageable);
        return PagedResponse.from(users.map(UserProfileResponse::from));
    }

    @Transactional
    public UserProfileResponse updateUserStatus(Long targetUserId, Long adminId, UserStatus targetStatus) {
        if (targetUserId.equals(adminId) && targetStatus == UserStatus.SUSPENDED) {
            throw new BadRequestException("You cannot suspend your own administrator account.");
        }
        User user = userService.getUserEntity(targetUserId);
        UserStatus previous = user.getStatus();
        user.setStatus(targetStatus);
        User saved = userRepository.save(user);
        auditService.record(AuditEntityType.USER, saved.getId(), "ADMIN_USER_STATUS_CHANGED",
                previous.name(), targetStatus.name(), adminId, "Updated by admin");
        return UserProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ItemResponse> listAllItems(
            String q, ItemType type, ItemStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        List<ItemStatus> statuses = status != null ? List.of(status) : null;
        Page<Item> items = itemRepository.findAll(
                ItemSpecifications.filterItems(q, type, null, null, statuses), pageable);
        return PagedResponse.from(items.map(item -> ItemResponse.from(item, true)));
    }

    @Transactional
    public ItemResponse moderateItem(Long itemId, Long adminId, AdminRequests.ModerateItemRequest request) {
        Item item = itemService.getItemEntity(itemId);
        User admin = userService.getUserEntity(adminId);

        ItemStatus previous = item.getStatus();
        item.setStatus(request.status());
        item.setModerationNote(StringUtils.hasText(request.moderationNote()) ? request.moderationNote().trim() : null);
        item.setReviewedBy(admin);
        item.setReviewedAt(Instant.now());

        Item saved = itemRepository.save(item);
        auditService.record(AuditEntityType.ITEM, saved.getId(), "ADMIN_ITEM_MODERATED",
                previous.name(), request.status().name(), adminId, request.moderationNote());
        return ItemResponse.from(saved, true);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ClaimResponse> listAllClaims(ClaimStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Claim> claims = status != null
                ? claimRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : claimRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PagedResponse.from(claims.map(ClaimResponse::from));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ContentReportResponse> listReports(ReportStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<ContentReport> reports = status != null
                ? contentReportRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : contentReportRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PagedResponse.from(reports.map(ContentReportResponse::from));
    }

    @Transactional
    public ContentReportResponse resolveReport(
            Long reportId, Long adminId, AdminRequests.ResolveReportRequest request) {
        ContentReport report = contentReportService.getReportEntity(reportId);
        User admin = userService.getUserEntity(adminId);

        ReportStatus previous = report.getStatus();
        report.setStatus(request.status());
        report.setAdminNotes(StringUtils.hasText(request.adminNotes()) ? request.adminNotes().trim() : null);
        report.setResolvedBy(admin);
        report.setResolvedAt(Instant.now());

        if (request.rejectItem() && report.getItem() != null) {
            Item item = report.getItem();
            ItemStatus prevItemStatus = item.getStatus();
            item.setStatus(ItemStatus.REJECTED);
            item.setModerationNote("Removed following content report #" + report.getId());
            item.setReviewedBy(admin);
            item.setReviewedAt(Instant.now());
            itemRepository.save(item);
            auditService.record(AuditEntityType.ITEM, item.getId(), "ADMIN_ITEM_REJECTED_VIA_REPORT",
                    prevItemStatus.name(), ItemStatus.REJECTED.name(), adminId, report.getReason());
        }

        ContentReport saved = contentReportRepository.save(report);
        auditService.record(AuditEntityType.REPORT, saved.getId(), "REPORT_RESOLVED",
                previous.name(), request.status().name(), adminId, request.adminNotes());
        return ContentReportResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getRecentAuditLogs() {
        return auditLogRepository.findTop20ByOrderByCreatedAtDesc();
    }
}
