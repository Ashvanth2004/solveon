package com.solveon.dto.problem;

import com.solveon.dto.user.UserSummaryDto;
import com.solveon.entity.ContextType;
import com.solveon.entity.ProblemDifficulty;
import com.solveon.entity.ProblemStatus;

import java.time.Instant;
import java.util.List;

public record ProblemDto(
        Long id,
        String title,
        String slug,
        String description,
        String codeSnippet,
        String programmingLanguage,
        ContextType contextType,
        String aiTriageSummary,
        ProblemDifficulty difficulty,
        ProblemStatus status,
        Boolean isUrgent,
        Integer viewCount,
        Integer solutionCount,
        Long acceptedSolutionId,
        UserSummaryDto author,
        CategoryDto category,
        DomainDto domain,
        List<String> tags,
        List<AttachmentDto> attachments,
        Instant createdAt,
        Instant updatedAt
) {}
