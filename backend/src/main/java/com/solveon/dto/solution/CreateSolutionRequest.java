package com.solveon.dto.solution;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSolutionRequest(
        @NotBlank(message = "Solution explanation is required")
        @Size(min = 10, max = 30000, message = "Solution explanation must be at least 10 characters")
        String content,

        @Size(max = 30000, message = "Code snippet cannot exceed 30,000 characters")
        String codeSnippet,

        @Size(max = 60, message = "Programming language must be under 60 characters")
        String programmingLanguage
) {}
