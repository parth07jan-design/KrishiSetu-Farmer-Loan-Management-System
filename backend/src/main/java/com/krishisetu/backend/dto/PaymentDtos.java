package com.krishisetu.backend.dto;

import com.krishisetu.backend.entity.PaymentMethod;
import com.krishisetu.backend.entity.PaymentStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PaymentDtos {
    private PaymentDtos() {}

    public record RazorpayConfigResponse(
            boolean configured,
            String mode,
            String keyId,
            String currency,
            String companyName,
            String message
    ) {}

    public record CreateOrderRequest(
            @NotNull(message = "EMI Schedule ID is required.")
            Long emiScheduleId
    ) {}

    public record RazorpayOrderResponse(
            Long paymentId,
            String receiptNo,
            String orderId,
            long amountPaise,
            BigDecimal amountInr,
            String currency,
            String keyId,
            String companyName,
            String checkoutUrl,
            String farmerName,
            String farmerEmail,
            String farmerPhone,
            String description
    ) {}

    public record VerifyRazorpayPaymentRequest(
            @NotBlank(message = "Razorpay Order ID is required.")
            String razorpayOrderId,
            @NotBlank(message = "Razorpay Payment ID is required.")
            String razorpayPaymentId,
            @NotBlank(message = "Razorpay Signature is required.")
            String razorpaySignature
    ) {}

    public record ManualPaymentRequest(
            @NotNull(message = "EMI Schedule ID is required.")
            Long emiScheduleId,
            @NotNull(message = "Payment method is required.")
            PaymentMethod paymentMethod,
            @NotBlank(message = "Unique transaction/receipt reference is required.")
            @Size(min = 4, max = 120)
            String externalReference,
            @Size(max = 300)
            String verificationNote
    ) {}

    public record PaymentResponse(
            Long id,
            String receiptNo,
            Long loanAccountId,
            String loanAccountNo,
            Long emiScheduleId,
            int installmentNo,
            Long farmerId,
            String farmerName,
            String farmerEmail,
            BigDecimal amount,
            PaymentMethod paymentMethod,
            String razorpayOrderId,
            String razorpayPaymentId,
            String externalReference,
            PaymentStatus status,
            String verifiedByName,
            String verificationNote,
            LocalDateTime paidAt,
            LocalDateTime createdAt
    ) {}
}
