package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.auth.AuthResponse;
import com.solveon.dto.auth.LoginRequest;
import com.solveon.dto.auth.RegisterRequest;
import com.solveon.dto.user.UserProfileDto;
import com.solveon.security.UserPrincipal;
import com.solveon.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account created successfully", response));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Signed in successfully", authService.login(request));
    }

    @PostMapping("/guest")
    public ApiResponse<AuthResponse> guestSession() {
        return ApiResponse.ok("Guest session ready", authService.guestSession());
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileDto> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(authService.getCurrentUser(principal.getId()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        // Stateless JWT logout; client removes stored token.
        return ApiResponse.ok("Signed out successfully", null);
    }
}
