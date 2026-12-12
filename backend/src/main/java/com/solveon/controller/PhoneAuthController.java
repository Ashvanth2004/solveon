package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.entity.PhoneSession;
import com.solveon.service.GoogleSheetsSyncService;
import com.solveon.service.PhoneAuthService;
import com.solveon.service.PhoneAuthService.PhoneAuthResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/auth/phone")
public class PhoneAuthController {

    private final PhoneAuthService phoneAuthService;
    private final GoogleSheetsSyncService sheetsSyncService;

    public PhoneAuthController(
            PhoneAuthService phoneAuthService,
            GoogleSheetsSyncService sheetsSyncService) {
        this.phoneAuthService = phoneAuthService;
        this.sheetsSyncService = sheetsSyncService;
    }

    @PostMapping
    public ApiResponse<PhoneAuthResult> enterPhone(@Valid @RequestBody PhoneLoginRequest request) {
        PhoneAuthResult result = phoneAuthService.loginWithPhone(request.phoneNumber(), request.displayName());
        return ApiResponse.ok("Phone connected", result);
    }

    @GetMapping("/status")
    public ApiResponse<GoogleSheetStatusDto> status() {
        List<PhoneEntryDto> recent = phoneAuthService.getRecentSessions().stream()
                .map(s -> new PhoneEntryDto(
                        s.getId(),
                        s.getPhoneNumber(),
                        s.getDisplayName(),
                        s.getSyncedToSheet(),
                        s.getSheetSyncStatus(),
                        s.getLastSeenAt()
                ))
                .toList();

        return ApiResponse.ok(new GoogleSheetStatusDto(
                sheetsSyncService.isConfigured(),
                sheetsSyncService.getWebhookUrl(),
                sheetsSyncService.getSpreadsheetUrl(),
                recent
        ));
    }

    @PutMapping("/config")
    public ApiResponse<GoogleSheetStatusDto> updateConfig(@RequestBody GoogleSheetConfigRequest request) {
        sheetsSyncService.updateConfig(request.webhookUrl(), request.spreadsheetUrl());
        phoneAuthService.resyncAllPending();
        return status();
    }

    @GetMapping("/export.csv")
    public ResponseEntity<String> exportCsv() {
        StringBuilder csv = new StringBuilder("PhoneNumber,DisplayName,SyncedToGoogleSheet,Status,LastSeenAt\n");
        for (PhoneSession s : phoneAuthService.getRecentSessions()) {
            csv.append(escape(s.getPhoneNumber())).append(',')
               .append(escape(s.getDisplayName())).append(',')
               .append(s.getSyncedToSheet()).append(',')
               .append(escape(s.getSheetSyncStatus())).append(',')
               .append(s.getLastSeenAt()).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"solveon-phone-users.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.toString());
    }

    private String escape(String v) {
        if (v == null) return "";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    public record PhoneLoginRequest(
            @NotBlank(message = "Phone number is required")
            @Size(min = 7, max = 30, message = "Enter a valid phone number")
            String phoneNumber,
            @Size(max = 120)
            String displayName
    ) {}

    public record GoogleSheetConfigRequest(String webhookUrl, String spreadsheetUrl) {}

    public record PhoneEntryDto(
            Long id,
            String phoneNumber,
            String displayName,
            Boolean syncedToSheet,
            String sheetSyncStatus,
            Instant lastSeenAt
    ) {}

    public record GoogleSheetStatusDto(
            boolean configured,
            String webhookUrl,
            String spreadsheetUrl,
            List<PhoneEntryDto> recentNumbers
    ) {}
}
