package com.findit.findit.controller;

import com.findit.findit.dto.PagedResponse;
import com.findit.findit.dto.VibeDtos;
import com.findit.findit.entity.VibeIntent;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.service.VibeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/vibes")
public class VibeController {

    private final VibeService vibeService;
    private final SecurityUtils securityUtils;

    public VibeController(VibeService vibeService, SecurityUtils securityUtils) {
        this.vibeService = vibeService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<VibeDtos.VibeProfileResponse>> browseProfiles(
            @RequestParam(required = false) VibeIntent intent,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(vibeService.browseProfiles(intent, q, page, size));
    }

    @GetMapping("/me")
    public ResponseEntity<VibeDtos.VibeProfileResponse> getMyProfile() {
        Long userId = securityUtils.requireCurrentUser().getId();
        VibeDtos.VibeProfileResponse profile = vibeService.getMyProfile(userId);
        return profile != null ? ResponseEntity.ok(profile) : ResponseEntity.noContent().build();
    }

    @PutMapping("/me")
    public ResponseEntity<VibeDtos.VibeProfileResponse> upsertMyProfile(
            @Valid @RequestBody VibeDtos.UpsertVibeProfileRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(vibeService.upsertMyProfile(userId, request));
    }

    @PostMapping(value = "/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VibeDtos.VibeProfileResponse> uploadVibePhoto(
            @RequestParam("file") MultipartFile file) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(vibeService.uploadVibePhoto(userId, file));
    }

    @PostMapping("/matches")
    public ResponseEntity<VibeDtos.VibeMatchResponse> sendMatch(
            @Valid @RequestBody VibeDtos.CreateVibeMatchRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(vibeService.sendMatch(userId, request));
    }

    @GetMapping("/matches")
    public ResponseEntity<List<VibeDtos.VibeMatchResponse>> getMyMatches() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(vibeService.getMyMatches(userId));
    }

    @PatchMapping("/matches/{id}/respond")
    public ResponseEntity<VibeDtos.VibeMatchResponse> respondToMatch(
            @PathVariable Long id,
            @RequestBody VibeDtos.RespondVibeMatchRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(vibeService.respondToMatch(id, userId, request.accept()));
    }
}
