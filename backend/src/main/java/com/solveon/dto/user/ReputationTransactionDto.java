package com.solveon.dto.user;

import java.time.Instant;

public record ReputationTransactionDto(
        Long id,
        Integer points,
        String reason,
        String sourceType,
        Long sourceId,
        String description,
        Instant createdAt
) {}
