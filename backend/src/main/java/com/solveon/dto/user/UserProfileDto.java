package com.solveon.dto.user;

import java.time.Instant;
import java.util.List;

public record UserProfileDto(
        Long id,
        String username,
        String email,
        String fullName,
        String bio,
        String avatarUrl,
        List<String> skills,
        Integer reputationPoints,
        List<String> roles,
        Boolean isSuspended,
        String themePreference,
        Boolean notifySolutions,
        Boolean notifyComments,
        Boolean notifyMessages,
        Boolean notifyUpvotes,
        String primaryDomainSlug,
        Boolean aiAutoTriage,
        long problemsPostedCount,
        long problemsSolvedCount,
        long solutionsSubmittedCount,
        long acceptedSolutionsCount,
        long aiVerifiedCount,
        Instant createdAt,
        List<ReputationTransactionDto> recentContributions
) {}
