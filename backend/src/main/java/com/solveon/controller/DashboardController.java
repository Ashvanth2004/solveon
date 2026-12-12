package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.dashboard.DashboardDto;
import com.solveon.security.UserPrincipal;
import com.solveon.service.DashboardService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<DashboardDto> getDashboard(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String domain) {
        Long userId = principal != null ? principal.getId() : null;
        return ApiResponse.ok(dashboardService.getDashboard(userId, domain));
    }
}
