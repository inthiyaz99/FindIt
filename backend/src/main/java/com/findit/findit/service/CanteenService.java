package com.findit.findit.service;

import com.findit.findit.dto.CanteenDtos;
import com.findit.findit.entity.*;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.ForbiddenOperationException;
import com.findit.findit.exception.InvalidStateTransitionException;
import com.findit.findit.exception.ResourceNotFoundException;
import com.findit.findit.repository.CanteenBookingRepository;
import com.findit.findit.repository.CanteenSpotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Year;
import java.util.List;

@Service
public class CanteenService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CanteenSpotRepository canteenSpotRepository;
    private final CanteenBookingRepository canteenBookingRepository;
    private final UserService userService;

    public CanteenService(
            CanteenSpotRepository canteenSpotRepository,
            CanteenBookingRepository canteenBookingRepository,
            UserService userService) {
        this.canteenSpotRepository = canteenSpotRepository;
        this.canteenBookingRepository = canteenBookingRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<CanteenDtos.CanteenSpotResponse> listActiveSpots() {
        return canteenSpotRepository.findByActiveTrueOrderByIdAsc()
                .stream()
                .map(CanteenDtos.CanteenSpotResponse::from)
                .toList();
    }

    @Transactional
    public CanteenDtos.CanteenBookingResponse createBooking(
            Long requesterId, CanteenDtos.CreateCanteenBookingRequest request) {
        if (requesterId.equals(request.partnerUserId())) {
            throw new BadRequestException("Please invite another campus member rather than booking with yourself.");
        }

        CanteenSpot spot = canteenSpotRepository.findById(request.canteenSpotId())
                .filter(CanteenSpot::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Campus canteen spot not found."));
        User requester = userService.getUserEntity(requesterId);
        User partner = userService.getUserEntity(request.partnerUserId());
        if (partner.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Invited user account is not active.");
        }

        CanteenBooking booking = new CanteenBooking();
        booking.setBookingCode(generateUniqueBookingCode());
        booking.setCanteenSpot(spot);
        booking.setRequester(requester);
        booking.setPartner(partner);
        booking.setFoodChoice(request.foodChoice().trim());
        booking.setBookingDate(request.bookingDate());
        booking.setTimeSlot(request.timeSlot().trim());
        booking.setTablePreference(StringUtils.hasText(request.tablePreference()) ? request.tablePreference().trim() : null);
        booking.setNote(StringUtils.hasText(request.note()) ? request.note().trim() : null);
        booking.setStatus(CanteenBookingStatus.PENDING);

        return CanteenDtos.CanteenBookingResponse.from(canteenBookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<CanteenDtos.CanteenBookingResponse> getMyBookings(Long userId) {
        return canteenBookingRepository.findAllForUser(userId)
                .stream()
                .map(CanteenDtos.CanteenBookingResponse::from)
                .toList();
    }

    @Transactional
    public CanteenDtos.CanteenBookingResponse updateStatus(
            Long bookingId, Long actorId, CanteenBookingStatus targetStatus) {
        CanteenBooking booking = canteenBookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Canteen booking not found."));

        boolean isRequester = booking.getRequester().getId().equals(actorId);
        boolean isPartner = booking.getPartner().getId().equals(actorId);
        if (!isRequester && !isPartner) {
            throw new ForbiddenOperationException("You are not a participant in this canteen booking.");
        }

        CanteenBookingStatus current = booking.getStatus();
        boolean valid = switch (current) {
            case PENDING -> ((targetStatus == CanteenBookingStatus.CONFIRMED || targetStatus == CanteenBookingStatus.DECLINED) && isPartner)
                    || (targetStatus == CanteenBookingStatus.CANCELLED);
            case CONFIRMED -> targetStatus == CanteenBookingStatus.CANCELLED || targetStatus == CanteenBookingStatus.COMPLETED;
            default -> false;
        };

        if (!valid) {
            throw new InvalidStateTransitionException(
                    "Invalid canteen booking transition from " + current + " to " + targetStatus + ".");
        }

        booking.setStatus(targetStatus);
        return CanteenDtos.CanteenBookingResponse.from(canteenBookingRepository.save(booking));
    }

    private String generateUniqueBookingCode() {
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 15; attempt++) {
            StringBuilder sb = new StringBuilder("CB-").append(year).append('-');
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!canteenBookingRepository.existsByBookingCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique canteen booking code.");
    }
}
