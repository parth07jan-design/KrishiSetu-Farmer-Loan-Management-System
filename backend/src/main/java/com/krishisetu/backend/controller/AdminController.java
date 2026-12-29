package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.AdminDtos.*;
import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.FarmerDtos.FarmerListItem;
import com.krishisetu.backend.dto.FarmerDtos.FarmerProfileResponse;
import com.krishisetu.backend.dto.LoanDtos.*;
import com.krishisetu.backend.dto.PaymentDtos.ManualPaymentRequest;
import com.krishisetu.backend.dto.PaymentDtos.PaymentResponse;
import com.krishisetu.backend.entity.LoanApplicationStatus;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import com.krishisetu.backend.service.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminReportService reportService;
    private final FarmerService farmerService;
    private final LoanService loanService;
    private final PaymentService paymentService;
    private final ReminderSchedulerService reminderSchedulerService;
    private final AuditLogService auditLogService;

    public AdminController(AdminReportService reportService,
                           FarmerService farmerService,
                           LoanService loanService,
                           PaymentService paymentService,
                           ReminderSchedulerService reminderSchedulerService,
                           AuditLogService auditLogService) {
        this.reportService = reportService;
        this.farmerService = farmerService;
        this.loanService = loanService;
        this.paymentService = paymentService;
        this.reminderSchedulerService = reminderSchedulerService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<DashboardStatsResponse> dashboard() {
        return ApiResponse.ok(reportService.getAdminDashboardStats());
    }

    @GetMapping("/farmers")
    public ApiResponse<List<FarmerListItem>> listFarmers(@RequestParam(required = false) String search) {
        return ApiResponse.ok(farmerService.listAllFarmers(search));
    }

    @GetMapping("/farmers/{userId}/profile")
    public ApiResponse<FarmerProfileResponse> getFarmerProfile(@PathVariable Long userId) {
        return ApiResponse.ok(farmerService.getProfile(userId));
    }

    @GetMapping("/applications")
    public ApiResponse<List<LoanApplicationResponse>> listApplications(
            @RequestParam(required = false) LoanApplicationStatus status) {
        return ApiResponse.ok(loanService.listAllApplications(status));
    }

    @PostMapping("/applications/{applicationId}/approve")
    public ApiResponse<LoanAccountResponse> approve(
            @PathVariable Long applicationId,
            @Valid @RequestBody LoanDecisionRequest req) {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        LoanAccountResponse loan = loanService.approveApplication(admin, applicationId, req);
        return ApiResponse.ok("Loan application approved and EMI schedule generated.", loan);
    }

    @PostMapping("/applications/{applicationId}/reject")
    public ApiResponse<LoanApplicationResponse> reject(
            @PathVariable Long applicationId,
            @Valid @RequestBody LoanDecisionRequest req) {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Loan application rejected.", loanService.rejectApplication(admin, applicationId, req));
    }

    @GetMapping("/loans")
    public ApiResponse<List<LoanAccountResponse>> listLoans() {
        return ApiResponse.ok(loanService.listAllLoans());
    }

    @PatchMapping("/loans/{loanAccountId}/status")
    public ApiResponse<LoanAccountResponse> updateLoanStatus(
            @PathVariable Long loanAccountId,
            @RequestBody UpdateLoanStatusRequest req) {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Loan status updated.",
                loanService.updateLoanStatus(admin, loanAccountId, req.status(), req.remarks()));
    }

    @GetMapping("/payments")
    public ApiResponse<List<PaymentResponse>> listPayments() {
        return ApiResponse.ok(paymentService.listAllPayments());
    }

    @PostMapping("/payments/manual")
    public ApiResponse<PaymentResponse> recordManualPayment(@Valid @RequestBody ManualPaymentRequest req) {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Verified manual payment recorded.", paymentService.recordVerifiedManualPayment(admin, req));
    }

    @GetMapping("/emis/overdue")
    public ApiResponse<List<EmiScheduleItemResponse>> overdueEmis() {
        return ApiResponse.ok(loanService.getOverdueEmis());
    }

    @PostMapping("/emis/{emiScheduleId}/remind")
    public ApiResponse<Void> sendManualReminder(@PathVariable Long emiScheduleId) {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        reminderSchedulerService.sendManualReminderForEmi(emiScheduleId);
        auditLogService.log(admin.id(), admin.email(), "MANUAL_REMINDER", "EMI_SCHEDULE", emiScheduleId,
                "Sent manual EMI reminder");
        return ApiResponse.ok("Reminder sent to farmer.", null);
    }

    @PostMapping("/reminders/run")
    public ApiResponse<ReminderRunResult> runRemindersNow() {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        ReminderRunResult result = reminderSchedulerService.runRemindersNow();
        auditLogService.log(admin.id(), admin.email(), "REMINDERS_TRIGGERED", "SYSTEM", null,
                "Triggered reminder job: overdue=" + result.markedOverdueCount()
                        + " dueSoon=" + result.dueSoonRemindersSent());
        return ApiResponse.ok("Reminder check completed.", result);
    }

    @GetMapping("/reports/portfolio")
    public ApiResponse<PortfolioReportResponse> portfolioReport() {
        return ApiResponse.ok(reportService.generatePortfolioReport());
    }

    @GetMapping("/settings")
    public ApiResponse<Map<String, String>> getSettings() {
        return ApiResponse.ok(reportService.getSettings());
    }

    @PutMapping("/settings")
    public ApiResponse<Map<String, String>> updateSettings(@RequestBody SettingUpdateRequest req) {
        CurrentUser admin = SecurityUtil.requireCurrentUser();
        Map<String, String> updated = reportService.updateSettings(req.settings());
        auditLogService.log(admin.id(), admin.email(), "SETTINGS_UPDATE", "APP_SETTINGS", null,
                "Updated keys: " + (req.settings() != null ? req.settings().keySet() : "[]"));
        return ApiResponse.ok("Settings saved successfully.", updated);
    }

    @GetMapping("/audit-logs")
    public ApiResponse<List<AuditLogResponse>> auditLogs() {
        return ApiResponse.ok(reportService.getAuditLogs());
    }
}
