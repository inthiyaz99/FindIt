package com.findit.findit.controller;

import com.findit.findit.dto.*;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;
    private final SecurityUtils securityUtils;

    public UserController(UserService userService, SecurityUtils securityUtils) {
        this.userService = userService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(userService.getCurrentProfile(userId));
    }

    @PutMapping
    public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserProfileResponse> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(userService.updateProfilePicture(userId, file));
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        userService.changePassword(userId, request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<UserDashboardSummary> getDashboardSummary() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(userService.getDashboardSummary(userId));
    }
}
