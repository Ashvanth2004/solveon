package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.admin.CreateReportRequest;
import com.solveon.dto.admin.CreateReportRequest.ReportDto;
import com.solveon.security.UserPrincipal;
import com.solveon.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final AdminService adminService;

    public ReportController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReportDto>> createReport(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateReportRequest request) {
        ReportDto dto = adminService.createReport(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Report submitted for moderation review", dto));
    }
}
