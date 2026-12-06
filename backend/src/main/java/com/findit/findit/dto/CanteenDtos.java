package com.findit.findit.dto;

import com.findit.findit.entity.CanteenBooking;
import com.findit.findit.entity.CanteenBookingStatus;
import com.findit.findit.entity.CanteenSpot;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public final class CanteenDtos {
    private CanteenDtos() {}

    public record CanteenSpotResponse(
        Long id,
        String name,
        String campusZone,
        String description,
        List<String> foodOptions,
        String seatingVibe,
        String imageUrl
    ) {
        public static CanteenSpotResponse from(CanteenSpot spot) {
            List<String> foods = Arrays.stream(spot.getFoodOptions().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            return new CanteenSpotResponse(
                    spot.getId(),
                    spot.getName(),
                    spot.getCampusZone(),
                    spot.getDescription(),
                    foods,
                    spot.getSeatingVibe(),
                    spot.getImageUrl()
            );
        }
    }

    public record CreateCanteenBookingRequest(
        @NotNull(message = "Please select a campus canteen spot.")
        Long canteenSpotId,

        @NotNull(message = "Please select a campus match or partner to invite.")
        Long partnerUserId,

        @NotBlank(message = "Please select or enter a food choice.")
        @Size(max = 180, message = "Food choice must not exceed 180 characters.")
        String foodChoice,

        @NotNull(message = "Booking date is required.")
        @FutureOrPresent(message = "Booking date cannot be in the past.")
        LocalDate bookingDate,

        @NotBlank(message = "Time slot is required.")
        @Size(max = 40, message = "Time slot must not exceed 40 characters.")
        String timeSlot,

        @Size(max = 80, message = "Table preference must not exceed 80 characters.")
        String tablePreference,

        @Size(max = 400, message = "Note must not exceed 400 characters.")
        String note
    ) {}

    public record UpdateCanteenBookingStatusRequest(
        @NotNull(message = "Target booking status is required.")
        CanteenBookingStatus status
    ) {}

    public record CanteenBookingResponse(
        Long id,
        String bookingCode,
        Long canteenSpotId,
        String canteenSpotName,
        String campusZone,
        Long requesterId,
        String requesterName,
        Long partnerId,
        String partnerName,
        String foodChoice,
        LocalDate bookingDate,
        String timeSlot,
        String tablePreference,
        String note,
        CanteenBookingStatus status,
        Instant createdAt
    ) {
        public static CanteenBookingResponse from(CanteenBooking booking) {
            return new CanteenBookingResponse(
                    booking.getId(),
                    booking.getBookingCode(),
                    booking.getCanteenSpot().getId(),
                    booking.getCanteenSpot().getName(),
                    booking.getCanteenSpot().getCampusZone(),
                    booking.getRequester().getId(),
                    booking.getRequester().getFullName(),
                    booking.getPartner().getId(),
                    booking.getPartner().getFullName(),
                    booking.getFoodChoice(),
                    booking.getBookingDate(),
                    booking.getTimeSlot(),
                    booking.getTablePreference(),
                    booking.getNote(),
                    booking.getStatus(),
                    booking.getCreatedAt()
            );
        }
    }
}
