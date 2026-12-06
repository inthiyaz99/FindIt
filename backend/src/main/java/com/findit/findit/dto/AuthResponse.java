package com.findit.findit.dto;

public record AuthResponse(
    String accessToken,
    String tokenType,
    UserProfileResponse user
) {
    public AuthResponse(String accessToken, UserProfileResponse user) {
        this(accessToken, "Bearer", user);
    }
}
