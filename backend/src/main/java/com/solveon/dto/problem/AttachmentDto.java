package com.solveon.dto.problem;

import java.time.Instant;

public record AttachmentDto(
        Long id,
        String fileName,
        String contentType,
        Long fileSize,
        String url,
        Instant createdAt
) {}
