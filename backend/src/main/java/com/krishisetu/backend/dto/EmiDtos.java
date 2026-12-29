package com.krishisetu.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class EmiDtos {
    private EmiDtos() {}

    public record EmiCalculateRequest(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int tenureMonths,
            LocalDate firstEmiDate
    ) {}

    public record EmiScheduleRow(
            int installmentNo,
            LocalDate dueDate,
            BigDecimal openingBalance,
            BigDecimal emiAmount,
            BigDecimal principalComponent,
            BigDecimal interestComponent,
            BigDecimal closingBalance
    ) {}

    public record EmiCalculationResponse(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int tenureMonths,
            BigDecimal monthlyEmi,
            BigDecimal totalInterest,
            BigDecimal totalRepayment,
            List<EmiScheduleRow> schedule
    ) {}
}
