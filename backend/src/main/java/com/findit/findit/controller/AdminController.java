package com.findit.findit.controller;

import com.findit.findit.dto.*;
import com.findit.findit.entity.*;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.service.AdminService;
import com.findit.findit.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ClaimService claimService;
    private final SecurityUtils securityUtils;

    public AdminController(
            AdminService adminService,
            ClaimService claimService,
            SecurityUtils securityUtils) {
        this.adminService = adminService;
        this.claimService = claimService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> getStats() {
        return ResponseEntity.ok(adminService.getPlatformStats());
    }

    @GetMapping("/users")
    public ResponseEntity<PagedResponse<UserProfileResponse>> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listUsers(q, page, size));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserProfileResponse> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminRequests.UpdateUserStatusRequest request) {
        Long adminId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(adminService.updateUserStatus(id, adminId, request.status()));
    }

    @GetMapping("/items")
    public ResponseEntity<PagedResponse<ItemResponse>> listItems(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ItemType type,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listAllItems(q, type, status, page, size));
    }

    @PatchMapping("/items/{id}/moderate")
    public ResponseEntity<ItemResponse> moderateItem(
            @PathVariable Long id,
            @Valid @RequestBody AdminRequests.ModerateItemRequest request) {
        Long adminId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(adminService.moderateItem(id, adminId, request));
    }

    @GetMapping("/claims")
    public ResponseEntity<PagedResponse<ClaimResponse>> listClaims(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listAllClaims(status, page, size));
    }

    @PatchMapping("/claims/{id}/decision")
    public ResponseEntity<ClaimResponse> decideClaim(
            @PathVariable Long id,
            @Valid @RequestBody ReviewClaimRequest request) {
        Long adminId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(claimService.reviewClaim(id, adminId, true, request));
    }

    @GetMapping("/reports")
    public ResponseEntity<PagedResponse<ContentReportResponse>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listReports(status, page, size));
    }

    @PatchMapping("/reports/{id}")
    public ResponseEntity<ContentReportResponse> resolveReport(
            @PathVariable Long id,
            @Valid @RequestBody AdminRequests.ResolveReportRequest request) {
        Long adminId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(adminService.resolveReport(id, adminId, request));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLog>> getAuditLogs() {
        return ResponseEntity.ok(adminService.getRecentAuditLogs());
    }
}
