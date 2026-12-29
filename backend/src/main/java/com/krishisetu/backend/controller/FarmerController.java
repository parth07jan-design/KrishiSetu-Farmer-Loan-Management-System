package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.AdminDtos.FarmerDashboardResponse;
import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.FarmerDtos.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import com.krishisetu.backend.service.AdminReportService;
import com.krishisetu.backend.service.FarmerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/farmer")
public class FarmerController {

    private final FarmerService farmerService;
    private final AdminReportService reportService;

    public FarmerController(FarmerService farmerService, AdminReportService reportService) {
        this.farmerService = farmerService;
        this.reportService = reportService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<FarmerDashboardResponse> dashboard() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(reportService.getFarmerDashboard(user.id()));
    }

    @GetMapping("/profile")
    public ApiResponse<FarmerProfileResponse> getProfile() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(farmerService.getProfile(user.id()));
    }

    @PutMapping("/profile")
    public ApiResponse<FarmerProfileResponse> updateProfile(@Valid @RequestBody FarmerProfileUpdateRequest req) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Profile updated successfully.", farmerService.updateProfile(user.id(), req));
    }
}
