package com.solveon.dto.discussion;

import com.solveon.entity.MessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ChatMessageDto(
        Long id,
        Long problemId,
        Long senderId,
        String senderUsername,
        String senderAvatarUrl,
        String content,
        MessageType messageType,
        Instant createdAt
) {
    public record SendChatRequest(
            @NotBlank(message = "Message content is required")
            @Size(max = 4000, message = "Message cannot exceed 4000 characters")
            String content
    ) {}
}
