package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.PaymentDtos.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import com.krishisetu.backend.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/config")
    public ApiResponse<RazorpayConfigResponse> config() {
        return ApiResponse.ok(paymentService.getPublicConfig());
    }

    @PostMapping("/razorpay/order")
    public ApiResponse<RazorpayOrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest req) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Payment order created.", paymentService.createRazorpayOrder(user, req.emiScheduleId()));
    }

    @PostMapping("/razorpay/verify")
    public ApiResponse<PaymentResponse> verify(@Valid @RequestBody VerifyRazorpayPaymentRequest req) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok("Payment verified successfully.", paymentService.verifyRazorpayPayment(user, req));
    }

    /**
     * Public callback used ONLY by the backend-hosted Razorpay Checkout HTML page.
     * Security relies on HMAC-SHA256 verification using server-side secret key.
     */
    @PostMapping("/razorpay/browser-verify")
    public ApiResponse<PaymentResponse> browserVerify(@Valid @RequestBody VerifyRazorpayPaymentRequest req) {
        return ApiResponse.ok("Payment verified successfully.", paymentService.verifyRazorpayPayment(null, req));
    }

    @GetMapping(value = "/checkout/{orderId}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> checkoutPage(@PathVariable String orderId) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(paymentService.buildCheckoutHtml(orderId));
    }

    @GetMapping("/order/{orderId}/status")
    public ApiResponse<PaymentResponse> orderStatus(@PathVariable String orderId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        PaymentResponse p = paymentService.getByOrderId(orderId);
        SecurityUtil.requireOwnerOrAdmin(user, p.farmerId());
        return ApiResponse.ok(p);
    }

    @GetMapping("/my")
    public ApiResponse<List<PaymentResponse>> myPayments() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(paymentService.getFarmerPayments(user.id()));
    }

    @GetMapping("/{paymentId}/receipt")
    public ApiResponse<PaymentResponse> receipt(@PathVariable Long paymentId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(paymentService.getPaymentReceipt(user, paymentId));
    }
}
