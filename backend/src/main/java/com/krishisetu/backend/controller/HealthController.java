package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.service.EmailService;
import com.krishisetu.backend.service.RazorpayClientService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final DataSource dataSource;
    private final RazorpayClientService razorpayClient;
    private final EmailService emailService;

    public HealthController(DataSource dataSource,
                            RazorpayClientService razorpayClient,
                            EmailService emailService) {
        this.dataSource = dataSource;
        this.razorpayClient = razorpayClient;
        this.emailService = emailService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        boolean dbOk = false;
        try (Connection c = dataSource.getConnection()) {
            dbOk = c.isValid(3);
        } catch (Exception ignored) {
            dbOk = false;
        }
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("status", dbOk ? "UP" : "DEGRADED");
        info.put("service", "krishisetu-backend");
        info.put("database", dbOk ? "CONNECTED" : "DISCONNECTED");
        info.put("razorpayConfigured", razorpayClient.isConfigured());
        info.put("smtpConfigured", emailService.isConfigured());
        return ApiResponse.ok(info);
    }
}
