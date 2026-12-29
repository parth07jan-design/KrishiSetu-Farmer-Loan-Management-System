package com.krishisetu.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class ApiModels {
    private ApiModels() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApiEnvelope<T>(boolean success, String code, String message, T data) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UserSummary(
            Long id, String fullName, String email, String phone,
            String role, String languagePref, boolean active, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuthResponse(String token, UserSummary user) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoanTypeInfo(
            String code, String labelEn, String labelHi, BigDecimal defaultInterestRate
    ) {
        @Override
        public String toString() {
            return labelEn + " (" + defaultInterestRate + "%)";
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FarmerProfile(
            Long userId, String fullName, String email, String phone, String languagePref,
            String fatherName, String village, String district, String state, String pincode, String address,
            BigDecimal landAreaAcres, String primaryCrop, String soilType, BigDecimal annualIncome,
            String idType, String idNumberMasked, String bankName, String accountHolder,
            String bankAccountMasked, String ifscCode, String kccNumber, LocalDateTime updatedAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FarmerListItem(
            Long userId, String fullName, String email, String phone,
            String village, String district, String state,
            BigDecimal landAreaAcres, String primaryCrop,
            boolean active, int totalApplications, int activeLoans, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoanDocument(
            Long id, Long applicationId, String docType, String originalFilename,
            String contentType, Long fileSizeBytes, LocalDateTime uploadedAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoanApplication(
            Long id, String applicationNo, Long farmerId, String farmerName,
            String farmerEmail, String farmerPhone, String loanType,
            BigDecimal requestedAmount, BigDecimal sanctionedAmount,
            Integer tenureMonths, BigDecimal interestRate, String purpose,
            String harvestSeason, String collateralDetails, String status,
            String adminRemarks, String reviewedByName, LocalDateTime reviewedAt,
            int documentCount, List<LoanDocument> documents,
            Long loanAccountId, String loanAccountNo, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmiScheduleRow(
            int installmentNo, LocalDate dueDate, BigDecimal openingBalance,
            BigDecimal emiAmount, BigDecimal principalComponent,
            BigDecimal interestComponent, BigDecimal closingBalance
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmiCalculationResponse(
            BigDecimal principal, BigDecimal annualInterestRate, int tenureMonths,
            BigDecimal monthlyEmi, BigDecimal totalInterest, BigDecimal totalRepayment,
            List<EmiScheduleRow> schedule
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoanAccount(
            Long id, String loanAccountNo, Long applicationId, String applicationNo,
            String loanType, Long farmerId, String farmerName, String farmerEmail, String farmerPhone,
            BigDecimal principalAmount, BigDecimal interestRate, Integer tenureMonths,
            BigDecimal monthlyEmi, BigDecimal totalInterest, BigDecimal totalRepayment,
            BigDecimal outstandingBalance, BigDecimal totalPaid,
            LocalDate disbursedDate, LocalDate firstEmiDate, LocalDate maturityDate,
            String status, int paidEmis, int pendingEmis, int overdueEmis,
            LocalDate nextDueDate, BigDecimal nextDueAmount, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmiScheduleItem(
            Long id, Long loanAccountId, String loanAccountNo, Long farmerId,
            String farmerName, String farmerPhone, String farmerEmail,
            int installmentNo, LocalDate dueDate, BigDecimal openingBalance,
            BigDecimal emiAmount, BigDecimal principalComponent, BigDecimal interestComponent,
            BigDecimal closingBalance, BigDecimal lateFee, BigDecimal totalPayable,
            String status, LocalDateTime paidAt, long daysOverdue
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RazorpayConfig(
            boolean configured, String mode, String keyId, String currency,
            String companyName, String message
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RazorpayOrder(
            Long paymentId, String receiptNo, String orderId, long amountPaise,
            BigDecimal amountInr, String currency, String keyId, String companyName,
            String checkoutUrl, String farmerName, String farmerEmail,
            String farmerPhone, String description
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payment(
            Long id, String receiptNo, Long loanAccountId, String loanAccountNo,
            Long emiScheduleId, int installmentNo, Long farmerId, String farmerName,
            String farmerEmail, BigDecimal amount, String paymentMethod,
            String razorpayOrderId, String razorpayPaymentId, String externalReference,
            String status, String verifiedByName, String verificationNote,
            LocalDateTime paidAt, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NotificationItem(
            Long id, String title, String message, String type,
            String relatedEntityType, Long relatedEntityId,
            boolean read, boolean emailSent, String emailError, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UnreadCount(long unreadCount) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AdminDashboardStats(
            long totalFarmers, long pendingApplications, long approvedApplications,
            long rejectedApplications, long activeLoans, long closedLoans,
            long overdueLoans, long overdueEmis,
            BigDecimal totalDisbursed, BigDecimal totalOutstanding,
            BigDecimal totalCollected, BigDecimal overdueAmount,
            Map<String, Long> applicationsByStatus,
            Map<String, BigDecimal> monthlyCollections
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FarmerDashboardStats(
            long totalApplications, long pendingApplications, long approvedApplications,
            long activeLoans, BigDecimal totalBorrowed, BigDecimal totalPaid,
            BigDecimal totalOutstanding, long overdueEmis, long unreadNotifications,
            String nextDueDate, BigDecimal nextDueAmount,
            Map<String, BigDecimal> loanSummaryByStatus
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReminderRunResult(
            int markedOverdueCount, int dueSoonRemindersSent, int overdueRemindersSent,
            int emailsAttempted, int emailsSent, LocalDateTime executedAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuditLogItem(
            Long id, String actorEmail, String action, String entityType,
            Long entityId, String details, LocalDateTime createdAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PortfolioReport(
            LocalDateTime generatedAt,
            AdminDashboardStats summary,
            List<LoanAccount> loans,
            List<EmiScheduleItem> overdueEmis
    ) {}
}
