package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.EmiDtos.EmiCalculateRequest;
import com.krishisetu.backend.dto.EmiDtos.EmiCalculationResponse;
import com.krishisetu.backend.service.EmiCalculatorService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/emi")
public class EmiController {

    private final EmiCalculatorService emiCalculatorService;

    public EmiController(EmiCalculatorService emiCalculatorService) {
        this.emiCalculatorService = emiCalculatorService;
    }

    @GetMapping("/calculate")
    public ApiResponse<EmiCalculationResponse> calculateGet(
            @RequestParam BigDecimal principal,
            @RequestParam BigDecimal rate,
            @RequestParam int tenureMonths,
            @RequestParam(required = false) LocalDate firstEmiDate) {
        return ApiResponse.ok(emiCalculatorService.calculate(principal, rate, tenureMonths, firstEmiDate));
    }

    @PostMapping("/calculate")
    public ApiResponse<EmiCalculationResponse> calculatePost(@RequestBody EmiCalculateRequest req) {
        return ApiResponse.ok(emiCalculatorService.calculate(
                req.principal(), req.annualInterestRate(), req.tenureMonths(), req.firstEmiDate()));
    }
}
