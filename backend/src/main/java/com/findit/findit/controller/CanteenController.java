package com.findit.findit.controller;

import com.findit.findit.dto.CanteenDtos;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.service.CanteenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/canteen")
public class CanteenController {

    private final CanteenService canteenService;
    private final SecurityUtils securityUtils;

    public CanteenController(CanteenService canteenService, SecurityUtils securityUtils) {
        this.canteenService = canteenService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/spots")
    public ResponseEntity<List<CanteenDtos.CanteenSpotResponse>> listActiveSpots() {
        return ResponseEntity.ok(canteenService.listActiveSpots());
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<CanteenDtos.CanteenBookingResponse>> getMyBookings() {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(canteenService.getMyBookings(userId));
    }

    @PostMapping("/bookings")
    public ResponseEntity<CanteenDtos.CanteenBookingResponse> createBooking(
            @Valid @RequestBody CanteenDtos.CreateCanteenBookingRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canteenService.createBooking(userId, request));
    }

    @PatchMapping("/bookings/{id}/status")
    public ResponseEntity<CanteenDtos.CanteenBookingResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody CanteenDtos.UpdateCanteenBookingStatusRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(canteenService.updateStatus(id, userId, request.status()));
    }
}
