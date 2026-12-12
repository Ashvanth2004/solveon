package com.solveon.dto.solution;

import com.solveon.dto.user.UserSummaryDto;
import com.solveon.entity.SolutionAuthorType;

import java.time.Instant;
import java.util.List;

public record SolutionDto(
        Long id,
        Long problemId,
        String problemTitle,
        UserSummaryDto author,
        SolutionAuthorType authorType,
        Boolean isAiVerified,
        String verifiedByUsername,
        String content,
        String codeSnippet,
        String programmingLanguage,
        Integer upvoteCount,
        Boolean isAccepted,
        Boolean upvotedByCurrentUser,
        List<CommentDto> comments,
        Instant createdAt,
        Instant updatedAt
) {}
