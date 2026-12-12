package com.solveon.dto.user;

public record LeaderboardEntryDto(
        int rank,
        UserSummaryDto user,
        long points,
        long acceptedSolutionsCount,
        long solutionsCount
) {}
