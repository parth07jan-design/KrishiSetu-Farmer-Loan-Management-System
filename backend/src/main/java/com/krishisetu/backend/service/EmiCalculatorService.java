package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.EmiDtos.EmiCalculationResponse;
import com.krishisetu.backend.dto.EmiDtos.EmiScheduleRow;
import com.krishisetu.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class EmiCalculatorService {

    private static final MathContext MC = new MathContext(20, RoundingMode.HALF_UP);
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");

    /**
     * Standard reducing-balance EMI calculation:
     *   EMI = P * r * (1 + r)^n / ((1 + r)^n - 1)
     * Final installment is adjusted by any rounding paise so closing balance is strictly 0.00.
     */
    public EmiCalculationResponse calculate(BigDecimal principal,
                                            BigDecimal annualInterestRate,
                                            int tenureMonths,
                                            LocalDate firstEmiDate) {
        if (principal == null || principal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PRINCIPAL", "Principal amount must be greater than zero.");
        }
        if (annualInterestRate == null || annualInterestRate.compareTo(BigDecimal.ZERO) < 0
                || annualInterestRate.compareTo(new BigDecimal("40")) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RATE", "Annual interest rate must be between 0% and 40%.");
        }
        if (tenureMonths < 1 || tenureMonths > 360) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TENURE", "Loan tenure must be between 1 and 360 months.");
        }

        BigDecimal p = principal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal rateAnnual = annualInterestRate.setScale(2, RoundingMode.HALF_UP);
        LocalDate start = (firstEmiDate != null) ? firstEmiDate : LocalDate.now().plusMonths(1);

        BigDecimal monthlyRate = rateAnnual.divide(TWELVE, MC).divide(HUNDRED, MC);
        BigDecimal emi;
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            emi = p.divide(BigDecimal.valueOf(tenureMonths), 2, RoundingMode.HALF_UP);
        } else {
            BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate, MC);
            BigDecimal factor = pow(onePlusR, tenureMonths);
            BigDecimal numerator = p.multiply(monthlyRate, MC).multiply(factor, MC);
            BigDecimal denominator = factor.subtract(BigDecimal.ONE, MC);
            emi = numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        }

        List<EmiScheduleRow> schedule = new ArrayList<>(tenureMonths);
        BigDecimal balance = p;
        BigDecimal totalInterest = BigDecimal.ZERO;
        BigDecimal totalRepayment = BigDecimal.ZERO;

        for (int i = 1; i <= tenureMonths; i++) {
            LocalDate dueDate = start.plusMonths(i - 1L);
            BigDecimal opening = balance;
            BigDecimal interest = opening.multiply(monthlyRate, MC).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principalPart;
            BigDecimal installmentEmi;
            BigDecimal closing;

            if (i == tenureMonths) {
                principalPart = opening;
                installmentEmi = principalPart.add(interest);
                closing = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                principalPart = emi.subtract(interest);
                if (principalPart.compareTo(opening) > 0) {
                    principalPart = opening;
                    installmentEmi = principalPart.add(interest);
                } else {
                    installmentEmi = emi;
                }
                closing = opening.subtract(principalPart);
            }

            totalInterest = totalInterest.add(interest);
            totalRepayment = totalRepayment.add(installmentEmi);
            balance = closing;

            schedule.add(new EmiScheduleRow(
                    i,
                    dueDate,
                    opening.setScale(2, RoundingMode.HALF_UP),
                    installmentEmi.setScale(2, RoundingMode.HALF_UP),
                    principalPart.setScale(2, RoundingMode.HALF_UP),
                    interest.setScale(2, RoundingMode.HALF_UP),
                    closing.setScale(2, RoundingMode.HALF_UP)
            ));
        }

        return new EmiCalculationResponse(
                p,
                rateAnnual,
                tenureMonths,
                emi.setScale(2, RoundingMode.HALF_UP),
                totalInterest.setScale(2, RoundingMode.HALF_UP),
                totalRepayment.setScale(2, RoundingMode.HALF_UP),
                schedule
        );
    }

    private BigDecimal pow(BigDecimal base, int exponent) {
        BigDecimal result = BigDecimal.ONE;
        BigDecimal cur = base;
        int exp = exponent;
        while (exp > 0) {
            if ((exp & 1) == 1) {
                result = result.multiply(cur, MC);
            }
            cur = cur.multiply(cur, MC);
            exp >>= 1;
        }
        return result;
    }
}
