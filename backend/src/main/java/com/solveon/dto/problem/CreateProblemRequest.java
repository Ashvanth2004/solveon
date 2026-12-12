package com.solveon.dto.problem;

import com.solveon.entity.ContextType;
import com.solveon.entity.ProblemDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateProblemRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 200, message = "Title must be between 5 and 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 20, max = 20000, message = "Description must be at least 20 characters")
        String description,

        @Size(max = 30000, message = "Context snippet cannot exceed 30,000 characters")
        String codeSnippet,

        @Size(max = 60, message = "Language or tool must be under 60 characters")
        String programmingLanguage,

        ContextType contextType,

        String domainSlug,

        ProblemDifficulty difficulty,

        Long categoryId,

        List<String> tags,

        Boolean isUrgent,

        List<Long> attachmentIds,

        Boolean triggerAiTriage
) {}
