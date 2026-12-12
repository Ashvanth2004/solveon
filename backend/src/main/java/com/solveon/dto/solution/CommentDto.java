package com.solveon.dto.solution;

import com.solveon.dto.user.UserSummaryDto;

import java.time.Instant;

public record CommentDto(
        Long id,
        Long problemId,
        Long solutionId,
        UserSummaryDto author,
        String content,
        Instant createdAt,
        Instant updatedAt
) {}
