package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.AuthDtos.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import com.krishisetu.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest req) {
        AuthResponse res = authService.registerFarmer(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Farmer registration successful.", res));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok("Login successful.", authService.login(req));
    }

    @GetMapping("/me")
    public ApiResponse<UserSummary> me() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(authService.getCurrentUser(user.id()));
    }

    @PatchMapping("/language")
    public ApiResponse<UserSummary> updateLanguage(@Valid @RequestBody LanguageRequest req) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Language preference updated.", authService.updateLanguage(user.id(), req.languagePref()));
    }
}
