package com.solveon.dto.user;

import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateProfileRequest(
        @Size(max = 120, message = "Full name must be under 120 characters")
        String fullName,

        @Size(max = 2000, message = "Bio must be under 2000 characters")
        String bio,

        @Size(max = 500, message = "Avatar URL must be under 500 characters")
        String avatarUrl,

        List<String> skills
) {}
