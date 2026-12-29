package com.krishisetu.backend.dto;

import com.krishisetu.backend.entity.EmiStatus;
import com.krishisetu.backend.entity.LoanAccountStatus;
import com.krishisetu.backend.entity.LoanApplicationStatus;
import com.krishisetu.backend.entity.LoanType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class LoanDtos {
    private LoanDtos() {}

    public record LoanTypeInfo(
            LoanType code,
            String labelEn,
            String labelHi,
            BigDecimal defaultInterestRate
    ) {}

    public record CreateLoanApplicationRequest(
            @NotNull(message = "Loan type is required.")
            LoanType loanType,

            @NotNull(message = "Requested amount is required.")
            @DecimalMin(value = "1000.00", message = "Minimum loan amount is Rs. 1,000.")
            @DecimalMax(value = "5000000.00", message = "Maximum loan amount is Rs. 50,00,000.")
            BigDecimal requestedAmount,

            @NotNull(message = "Tenure is required.")
            @Min(value = 3, message = "Minimum tenure is 3 months.")
            @Max(value = 240, message = "Maximum tenure is 240 months.")
            Integer tenureMonths,

            @NotBlank(message = "Loan purpose is required.")
            @Size(min = 10, max = 500, message = "Purpose must be between 10 and 500 characters.")
            String purpose,

            @Size(max = 60) String harvestSeason,
            @Size(max = 300) String collateralDetails
    ) {}

    public record LoanDecisionRequest(
            @DecimalMin(value = "1000.00", message = "Sanctioned amount must be at least Rs. 1,000.")
            @DecimalMax(value = "5000000.00", message = "Sanctioned amount exceeds maximum limit.")
            BigDecimal sanctionedAmount,

            @DecimalMin(value = "0.00", message = "Interest rate cannot be negative.")
            @DecimalMax(value = "36.00", message = "Interest rate cannot exceed 36%.")
            BigDecimal interestRate,

            LocalDate firstEmiDate,

            @NotBlank(message = "Please enter remarks for your decision.")
            @Size(max = 500)
            String remarks
    ) {}

    public record LoanDocumentResponse(
            Long id,
            Long applicationId,
            String docType,
            String originalFilename,
            String contentType,
            Long fileSizeBytes,
            LocalDateTime uploadedAt
    ) {}

    public record LoanApplicationResponse(
            Long id,
            String applicationNo,
            Long farmerId,
            String farmerName,
            String farmerEmail,
            String farmerPhone,
            LoanType loanType,
            BigDecimal requestedAmount,
            BigDecimal sanctionedAmount,
            Integer tenureMonths,
            BigDecimal interestRate,
            String purpose,
            String harvestSeason,
            String collateralDetails,
            LoanApplicationStatus status,
            String adminRemarks,
            String reviewedByName,
            LocalDateTime reviewedAt,
            int documentCount,
            List<LoanDocumentResponse> documents,
            Long loanAccountId,
            String loanAccountNo,
            LocalDateTime createdAt
    ) {}

    public record EmiScheduleItemResponse(
            Long id,
            Long loanAccountId,
            String loanAccountNo,
            Long farmerId,
            String farmerName,
            String farmerPhone,
            String farmerEmail,
            int installmentNo,
            LocalDate dueDate,
            BigDecimal openingBalance,
            BigDecimal emiAmount,
            BigDecimal principalComponent,
            BigDecimal interestComponent,
            BigDecimal closingBalance,
            BigDecimal lateFee,
            BigDecimal totalPayable,
            EmiStatus status,
            LocalDateTime paidAt,
            long daysOverdue
    ) {}

    public record LoanAccountResponse(
            Long id,
            String loanAccountNo,
            Long applicationId,
            String applicationNo,
            LoanType loanType,
            Long farmerId,
            String farmerName,
            String farmerEmail,
            String farmerPhone,
            BigDecimal principalAmount,
            BigDecimal interestRate,
            Integer tenureMonths,
            BigDecimal monthlyEmi,
            BigDecimal totalInterest,
            BigDecimal totalRepayment,
            BigDecimal outstandingBalance,
            BigDecimal totalPaid,
            LocalDate disbursedDate,
            LocalDate firstEmiDate,
            LocalDate maturityDate,
            LoanAccountStatus status,
            int paidEmis,
            int pendingEmis,
            int overdueEmis,
            LocalDate nextDueDate,
            BigDecimal nextDueAmount,
            LocalDateTime createdAt
    ) {}
}
