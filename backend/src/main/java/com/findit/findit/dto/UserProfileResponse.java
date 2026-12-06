package com.findit.findit.dto;

import com.findit.findit.entity.Role;
import com.findit.findit.entity.User;
import com.findit.findit.entity.UserStatus;

import java.time.Instant;

public record UserProfileResponse(
    Long id,
    String fullName,
    String email,
    String phoneNumber,
    String profileImageUrl,
    Role role,
    UserStatus status,
    Instant createdAt,
    Instant updatedAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getPhoneNumber(),
            user.getProfileImageUrl(),
            user.getRole(),
            user.getStatus(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}
