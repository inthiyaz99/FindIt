package com.findit.findit.dto;

import com.findit.findit.entity.VibeIntent;
import com.findit.findit.entity.VibeMatch;
import com.findit.findit.entity.VibeMatchStatus;
import com.findit.findit.entity.VibeProfile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

public final class VibeDtos {
    private VibeDtos() {}

    public record UpsertVibeProfileRequest(
        @Size(max = 80, message = "Display name must not exceed 80 characters.")
        String displayAlias,

        @NotBlank(message = "Department or major is required.")
        @Size(min = 2, max = 100, message = "Department must be between 2 and 100 characters.")
        String department,

        @NotBlank(message = "Campus year is required.")
        @Size(min = 2, max = 40, message = "Campus year must be between 2 and 40 characters.")
        String campusYear,

        @NotNull(message = "Intent is required.")
        VibeIntent intent,

        @NotBlank(message = "Bio is required.")
        @Size(min = 10, max = 1000, message = "Bio must be between 10 and 1000 characters.")
        String bio,

        @NotBlank(message = "Please add at least one interest or vibe tag.")
        @Size(max = 500, message = "Interests must not exceed 500 characters.")
        String interests,

        @Size(max = 150, message = "Favorite canteen food must not exceed 150 characters.")
        String favoriteFood,

        @Size(max = 250, message = "Vibe prompt must not exceed 250 characters.")
        String vibePrompt,

        boolean active
    ) {}

    public record VibeProfileResponse(
        Long id,
        Long userId,
        String displayName,
        String department,
        String campusYear,
        VibeIntent intent,
        String bio,
        List<String> interests,
        String favoriteFood,
        String vibePrompt,
        String imageUrl,
        boolean active,
        Instant updatedAt
    ) {
        public static VibeProfileResponse from(VibeProfile profile) {
            String name = StringUtils.hasText(profile.getDisplayAlias())
                    ? profile.getDisplayAlias()
                    : profile.getUser().getFullName();
            String avatar = StringUtils.hasText(profile.getImageUrl())
                    ? profile.getImageUrl()
                    : profile.getUser().getProfileImageUrl();
            List<String> interestList = Arrays.stream(profile.getInterests().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();

            return new VibeProfileResponse(
                    profile.getId(),
                    profile.getUser().getId(),
                    name,
                    profile.getDepartment(),
                    profile.getCampusYear(),
                    profile.getIntent(),
                    profile.getBio(),
                    interestList,
                    profile.getFavoriteFood(),
                    profile.getVibePrompt(),
                    avatar,
                    profile.isActive(),
                    profile.getUpdatedAt()
            );
        }
    }

    public record CreateVibeMatchRequest(
        @NotNull(message = "Target user ID is required.")
        Long receiverUserId,

        @Size(max = 400, message = "Intro note must not exceed 400 characters.")
        String introNote
    ) {}

    public record RespondVibeMatchRequest(
        boolean accept
    ) {}

    public record VibeMatchResponse(
        Long id,
        Long senderId,
        String senderName,
        String senderAvatarUrl,
        Long receiverId,
        String receiverName,
        String receiverAvatarUrl,
        VibeMatchStatus status,
        String introNote,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static VibeMatchResponse from(VibeMatch match) {
            return new VibeMatchResponse(
                    match.getId(),
                    match.getSender().getId(),
                    match.getSender().getFullName(),
                    match.getSender().getProfileImageUrl(),
                    match.getReceiver().getId(),
                    match.getReceiver().getFullName(),
                    match.getReceiver().getProfileImageUrl(),
                    match.getStatus(),
                    match.getIntroNote(),
                    match.getCreatedAt(),
                    match.getUpdatedAt()
            );
        }
    }
}
