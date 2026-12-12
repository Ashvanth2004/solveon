package com.solveon.dto.notification;

import com.solveon.entity.NotificationType;

import java.time.Instant;

public record NotificationDto(
        Long id,
        NotificationType type,
        String title,
        String message,
        String linkUrl,
        Long referenceId,
        Boolean isRead,
        String actorUsername,
        String actorAvatarUrl,
        Instant createdAt
) {}
