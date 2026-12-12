package com.solveon.dto.auth;

import com.solveon.dto.user.UserProfileDto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        UserProfileDto user
) {}
