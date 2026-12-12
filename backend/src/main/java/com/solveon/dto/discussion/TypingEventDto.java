package com.solveon.dto.discussion;

public record TypingEventDto(
        Long problemId,
        String username,
        boolean typing
) {}
