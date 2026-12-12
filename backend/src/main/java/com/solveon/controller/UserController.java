package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.user.*;
import com.solveon.security.UserPrincipal;
import com.solveon.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users/profile/{username}")
    public ApiResponse<UserProfileDto> getProfile(
            @PathVariable String username,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long viewerId = principal != null ? principal.getId() : null;
        return ApiResponse.ok(userService.getProfileByUsername(username, viewerId));
    }

    @PutMapping("/users/me/profile")
    public ApiResponse<UserProfileDto> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("Profile updated", userService.updateProfile(principal.getId(), request));
    }

    @PutMapping("/users/me/settings")
    public ApiResponse<UserProfileDto> updateSettings(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateSettingsRequest request) {
        return ApiResponse.ok("Settings saved", userService.updateSettings(principal.getId(), request));
    }

    @PutMapping("/users/me/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(principal.getId(), request);
        return ApiResponse.ok("Password updated successfully", null);
    }

    @GetMapping("/leaderboard")
    public ApiResponse<List<LeaderboardEntryDto>> getLeaderboard(
            @RequestParam(defaultValue = "all-time") String period,
            @RequestParam(required = false) String domain,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(userService.getLeaderboard(period, domain, limit));
    }
}
