package com.findit.findit.controller;

import com.findit.findit.dto.ClaimMoreInfoRequest;
import com.findit.findit.dto.ClaimResponse;
import com.findit.findit.dto.CreateClaimRequest;
import com.findit.findit.dto.ReviewClaimRequest;
import com.findit.findit.entity.Role;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.security.UserPrincipal;
import com.findit.findit.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;
    private final SecurityUtils securityUtils;

    public ClaimController(ClaimService claimService, SecurityUtils securityUtils) {
        this.claimService = claimService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ClaimResponse> submitClaim(@Valid @RequestBody CreateClaimRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(claimService.submitClaim(userId, request));
    }

    @GetMapping("/submitted")
    public ResponseEntity<List<ClaimResponse>> getSubmittedClaims() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(claimService.getMySubmittedClaims(userId));
    }

    @GetMapping("/received")
    public ResponseEntity<List<ClaimResponse>> getReceivedClaims() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(claimService.getReceivedClaims(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClaimResponse> getClaimById(@PathVariable Long id) {
        UserPrincipal current = securityUtils.requireCurrentUser();
        return ResponseEntity.ok(claimService.getClaimById(id, current.getId(), current.getRole() == Role.ADMIN));
    }

    @PatchMapping("/{id}/respond")
    public ResponseEntity<ClaimResponse> respondToMoreInfo(
            @PathVariable Long id,
            @Valid @RequestBody ClaimMoreInfoRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(claimService.respondToMoreInfo(id, userId, request));
    }

    @PatchMapping("/{id}/review")
    public ResponseEntity<ClaimResponse> reviewClaim(
            @PathVariable Long id,
            @Valid @RequestBody ReviewClaimRequest request) {
        UserPrincipal current = securityUtils.requireCurrentUser();
        return ResponseEntity.ok(
                claimService.reviewClaim(id, current.getId(), current.getRole() == Role.ADMIN, request));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ClaimResponse> completeHandover(@PathVariable Long id) {
        UserPrincipal current = securityUtils.requireCurrentUser();
        return ResponseEntity.ok(
                claimService.completeHandover(id, current.getId(), current.getRole() == Role.ADMIN));
    }
}
