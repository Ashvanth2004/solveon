package com.solveon.dto.user;

import java.util.List;

public record UserSummaryDto(
        Long id,
        String username,
        String fullName,
        String avatarUrl,
        Integer reputationPoints,
        List<String> skills
) {}
