package com.krishisetu.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class FarmerDtos {
    private FarmerDtos() {}

    public record FarmerProfileUpdateRequest(
            @Size(max = 120) String fullName,
            @Pattern(regexp = "^$|^[6-9]\\d{9}$", message = "Phone must be a valid 10-digit Indian mobile number.")
            String phone,
            @Size(max = 120) String fatherName,
            @Size(max = 100) String village,
            @Size(max = 100) String district,
            @Size(max = 100) String state,
            @Pattern(regexp = "^$|^\\d{6}$", message = "Pincode must be 6 digits.")
            String pincode,
            @Size(max = 300) String address,
            @DecimalMin(value = "0.0", message = "Land area cannot be negative.")
            @DecimalMax(value = "10000.0", message = "Land area seems too large.")
            BigDecimal landAreaAcres,
            @Size(max = 100) String primaryCrop,
            @Size(max = 60) String soilType,
            @DecimalMin(value = "0.0", message = "Annual income cannot be negative.")
            BigDecimal annualIncome,
            @Size(max = 30) String idType,
            @Size(max = 40) String idNumber,
            @Size(max = 120) String bankName,
            @Size(max = 120) String accountHolder,
            @Size(max = 40) String bankAccountNumber,
            @Pattern(regexp = "^$|^[A-Z]{4}0[A-Z0-9]{6}$", message = "IFSC must match standard 11-character format (e.g. SBIN0001234).")
            String ifscCode,
            @Size(max = 40) String kccNumber
    ) {}

    public record FarmerProfileResponse(
            Long userId,
            String fullName,
            String email,
            String phone,
            String languagePref,
            String fatherName,
            String village,
            String district,
            String state,
            String pincode,
            String address,
            BigDecimal landAreaAcres,
            String primaryCrop,
            String soilType,
            BigDecimal annualIncome,
            String idType,
            String idNumberMasked,
            String bankName,
            String accountHolder,
            String bankAccountMasked,
            String ifscCode,
            String kccNumber,
            LocalDateTime updatedAt
    ) {}

    public record FarmerListItem(
            Long userId,
            String fullName,
            String email,
            String phone,
            String village,
            String district,
            String state,
            BigDecimal landAreaAcres,
            String primaryCrop,
            boolean active,
            int totalApplications,
            int activeLoans,
            LocalDateTime createdAt
    ) {}
}
