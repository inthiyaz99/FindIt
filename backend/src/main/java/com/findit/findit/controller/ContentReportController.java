package com.findit.findit.controller;

import com.findit.findit.dto.ContentReportResponse;
import com.findit.findit.dto.CreateContentReportRequest;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.service.ContentReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ContentReportController {

    private final ContentReportService contentReportService;
    private final SecurityUtils securityUtils;

    public ContentReportController(ContentReportService contentReportService, SecurityUtils securityUtils) {
        this.contentReportService = contentReportService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ContentReportResponse> createReport(
            @Valid @RequestBody CreateContentReportRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contentReportService.createReport(userId, request));
    }
}
