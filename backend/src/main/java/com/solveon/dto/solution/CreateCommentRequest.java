package com.solveon.dto.solution;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @NotBlank(message = "Comment cannot be empty")
        @Size(min = 2, max = 3000, message = "Comment must be between 2 and 3000 characters")
        String content
) {}
