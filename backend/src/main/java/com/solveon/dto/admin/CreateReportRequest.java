package com.solveon.dto.admin;

import com.solveon.entity.ReportStatus;
import com.solveon.entity.ReportTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateReportRequest(
        @NotNull(message = "Target type is required")
        ReportTargetType targetType,

        @NotNull(message = "Target id is required")
        Long targetId,

        @NotBlank(message = "Reason is required")
        @Size(max = 120, message = "Reason must be under 120 characters")
        String reason,

        @Size(max = 2000, message = "Details must be under 2000 characters")
        String details
) {
    public record ReportDto(
            Long id,
            String reporterUsername,
            ReportTargetType targetType,
            Long targetId,
            String reason,
            String details,
            ReportStatus status,
            String resolutionNotes,
            String resolvedByUsername,
            Instant resolvedAt,
            Instant createdAt
    ) {}

    public record ResolveReportRequest(
            @NotNull(message = "Status is required")
            ReportStatus status,
            @Size(max = 2000)
            String resolutionNotes
    ) {}

    public record SuspendUserRequest(
            boolean suspended,
            @Size(max = 500)
            String reason
    ) {}

    public record AdminStatsDto(
            long totalUsers,
            long activeUsers,
            long suspendedUsers,
            long totalProblems,
            long solvedProblems,
            long totalSolutions,
            long pendingReports
    ) {}
}
