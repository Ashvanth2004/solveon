package com.solveon.dto.discussion;

import com.solveon.dto.user.UserSummaryDto;

import java.util.List;

public record PresenceEventDto(
        Long problemId,
        List<UserSummaryDto> onlineUsers,
        String eventType,
        String username
) {}
