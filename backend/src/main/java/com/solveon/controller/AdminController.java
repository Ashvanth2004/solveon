package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.PagedResponse;
import com.solveon.dto.admin.CreateReportRequest.*;
import com.solveon.dto.user.UserProfileDto;
import com.solveon.entity.ReportStatus;
import com.solveon.security.UserPrincipal;
import com.solveon.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public ApiResponse<AdminStatsDto> getStats() {
        return ApiResponse.ok(adminService.getStats());
    }

    @GetMapping("/users")
    public ApiResponse<PagedResponse<UserProfileDto>> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ApiResponse.ok(adminService.listUsers(q, page, size));
    }

    @PatchMapping("/users/{userId}/suspend")
    public ApiResponse<UserProfileDto> suspendUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SuspendUserRequest request) {
        return ApiResponse.ok("User status updated", adminService.suspendUser(userId, principal.getId(), request));
    }

    @GetMapping("/reports")
    public ApiResponse<PagedResponse<ReportDto>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ApiResponse.ok(adminService.listReports(status, page, size));
    }

    @PatchMapping("/reports/{reportId}")
    public ApiResponse<ReportDto> resolveReport(
            @PathVariable Long reportId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ResolveReportRequest request) {
        return ApiResponse.ok("Report updated", adminService.resolveReport(reportId, principal.getId(), request));
    }

    @DeleteMapping("/problems/{problemId}")
    public ApiResponse<Void> removeProblem(@PathVariable Long problemId) {
        adminService.removeProblem(problemId);
        return ApiResponse.ok("Problem removed by administrator", null);
    }
}
