package com.krishisetu.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class AdminDtos {
    private AdminDtos() {}

    public record DashboardStatsResponse(
            long totalFarmers,
            long pendingApplications,
            long approvedApplications,
            long rejectedApplications,
            long activeLoans,
            long closedLoans,
            long overdueLoans,
            long overdueEmis,
            BigDecimal totalDisbursed,
            BigDecimal totalOutstanding,
            BigDecimal totalCollected,
            BigDecimal overdueAmount,
            Map<String, Long> applicationsByStatus,
            Map<String, BigDecimal> monthlyCollections
    ) {}

    public record FarmerDashboardResponse(
            long totalApplications,
            long pendingApplications,
            long approvedApplications,
            long activeLoans,
            BigDecimal totalBorrowed,
            BigDecimal totalPaid,
            BigDecimal totalOutstanding,
            long overdueEmis,
            long unreadNotifications,
            String nextDueDate,
            BigDecimal nextDueAmount,
            Map<String, BigDecimal> loanSummaryByStatus
    ) {}

    public record ReminderRunResult(
            int markedOverdueCount,
            int dueSoonRemindersSent,
            int overdueRemindersSent,
            int emailsAttempted,
            int emailsSent,
            LocalDateTime executedAt
    ) {}

    public record SettingUpdateRequest(Map<String, String> settings) {}

    public record AuditLogResponse(
            Long id,
            String actorEmail,
            String action,
            String entityType,
            Long entityId,
            String details,
            LocalDateTime createdAt
    ) {}

    public record PortfolioReportResponse(
            LocalDateTime generatedAt,
            DashboardStatsResponse summary,
            List<LoanDtos.LoanAccountResponse> loans,
            List<LoanDtos.EmiScheduleItemResponse> overdueEmis
    ) {}

    public record UpdateLoanStatusRequest(
            String status,
            String remarks
    ) {}
}
