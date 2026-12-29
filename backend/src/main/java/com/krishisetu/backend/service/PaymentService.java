package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.PaymentDtos.*;
import com.krishisetu.backend.entity.*;
import com.krishisetu.backend.exception.ApiException;
import com.krishisetu.backend.repository.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final UserRepository userRepository;
    private final RazorpayClientService razorpayClient;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final int serverPort;

    public PaymentService(PaymentRepository paymentRepository,
                          EmiScheduleRepository emiScheduleRepository,
                          LoanAccountRepository loanAccountRepository,
                          UserRepository userRepository,
                          RazorpayClientService razorpayClient,
                          NotificationService notificationService,
                          AuditLogService auditLogService,
                          @Value("${server.port:8080}") int serverPort) {
        this.paymentRepository = paymentRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.loanAccountRepository = loanAccountRepository;
        this.userRepository = userRepository;
        this.razorpayClient = razorpayClient;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.serverPort = serverPort;
    }

    public RazorpayConfigResponse getPublicConfig() {
        boolean configured = razorpayClient.isConfigured();
        String keyId = razorpayClient.getPublicKeyId();
        String mode = keyId.startsWith("rzp_live_") ? "LIVE" : "TEST";
        String msg = configured
                ? "Razorpay " + mode + " gateway is configured and ready."
                : "Razorpay TEST keys are not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in backend/src/main/resources/application-local.properties.";
        return new RazorpayConfigResponse(configured, mode, keyId, razorpayClient.getCurrency(),
                razorpayClient.getCompanyName(), msg);
    }

    @Transactional
    public RazorpayOrderResponse createRazorpayOrder(CurrentUser currentUser, Long emiScheduleId) {
        EmiSchedule emi = emiScheduleRepository.findByIdForUpdate(emiScheduleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EMI installment not found."));
        LoanAccount loan = emi.getLoanAccount();
        SecurityUtil.requireOwnerOrAdmin(currentUser, loan.getFarmer().getId());

        if (emi.getStatus() == EmiStatus.PAID
                || paymentRepository.existsByEmiScheduleIdAndStatus(emi.getId(), PaymentStatus.VERIFIED)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMI_ALREADY_PAID",
                    "Installment #" + emi.getInstallmentNo() + " has already been paid.");
        }

        BigDecimal payable = emi.getEmiAmount().add(emi.getLateFee()).setScale(2, RoundingMode.HALF_UP);
        long amountPaise = payable.multiply(new BigDecimal("100")).longValueExact();
        String receiptNo = generateReceiptNo();

        Map<String, String> notes = new LinkedHashMap<>();
        notes.put("loanAccountNo", loan.getLoanAccountNo());
        notes.put("installmentNo", String.valueOf(emi.getInstallmentNo()));
        notes.put("farmerEmail", loan.getFarmer().getEmail());

        String orderId = razorpayClient.createOrder(amountPaise, receiptNo, notes);

        Payment payment = new Payment();
        payment.setReceiptNo(receiptNo);
        payment.setLoanAccount(loan);
        payment.setEmiSchedule(emi);
        payment.setFarmer(loan.getFarmer());
        payment.setAmount(payable);
        payment.setPaymentMethod(PaymentMethod.RAZORPAY);
        payment.setRazorpayOrderId(orderId);
        payment.setStatus(PaymentStatus.CREATED);
        payment = paymentRepository.save(payment);

        auditLogService.log(currentUser.id(), currentUser.email(), "PAYMENT_ORDER_CREATED", "PAYMENT", payment.getId(),
                "Created Razorpay order " + orderId + " for EMI #" + emi.getInstallmentNo()
                        + " of " + loan.getLoanAccountNo() + " amount=" + payable);

        String checkoutUrl = "http://localhost:" + serverPort + "/api/payments/checkout/" + orderId;
        return new RazorpayOrderResponse(
                payment.getId(),
                payment.getReceiptNo(),
                orderId,
                amountPaise,
                payable,
                razorpayClient.getCurrency(),
                razorpayClient.getPublicKeyId(),
                razorpayClient.getCompanyName(),
                checkoutUrl,
                loan.getFarmer().getFullName(),
                loan.getFarmer().getEmail(),
                loan.getFarmer().getPhone(),
                "EMI #" + emi.getInstallmentNo() + " - " + loan.getLoanAccountNo()
        );
    }

    @Transactional
    public PaymentResponse verifyRazorpayPayment(CurrentUser currentUser, VerifyRazorpayPaymentRequest req) {
        Payment payment = paymentRepository.findByRazorpayOrderId(req.razorpayOrderId().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND",
                        "Payment order not found."));

        if (currentUser != null) {
            SecurityUtil.requireOwnerOrAdmin(currentUser, payment.getFarmer().getId());
        }

        // Prevent duplicate processing
        if (payment.getStatus() == PaymentStatus.VERIFIED) {
            if (req.razorpayPaymentId().trim().equals(payment.getRazorpayPaymentId())) {
                return toDto(payment);
            }
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_PAYMENT",
                    "This order has already been verified with another payment ID.");
        }
        if (paymentRepository.existsByRazorpayPaymentId(req.razorpayPaymentId().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_PAYMENT_ID",
                    "This Razorpay payment ID has already been recorded.");
        }

        boolean validSignature = razorpayClient.verifySignature(
                req.razorpayOrderId().trim(),
                req.razorpayPaymentId().trim(),
                req.razorpaySignature().trim()
        );

        if (!validSignature) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setVerificationNote("Signature verification failed.");
            paymentRepository.save(payment);

            notificationService.notify(
                    payment.getFarmer(),
                    NotificationType.PAYMENT_FAILED,
                    "Payment Verification Failed",
                    "Payment verification failed for order " + payment.getRazorpayOrderId()
                            + ". No EMI was marked paid. Please try again or contact support.",
                    "PAYMENT",
                    payment.getId(),
                    false
            );
            auditLogService.log(
                    currentUser != null ? currentUser.id() : payment.getFarmer().getId(),
                    currentUser != null ? currentUser.email() : payment.getFarmer().getEmail(),
                    "PAYMENT_VERIFY_FAILED", "PAYMENT", payment.getId(),
                    "Invalid HMAC-SHA256 signature for order " + payment.getRazorpayOrderId()
            );
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SIGNATURE",
                    "Razorpay payment signature verification failed. Payment was NOT recorded as paid.");
        }

        EmiSchedule emi = emiScheduleRepository.findByIdForUpdate(payment.getEmiSchedule().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EMI not found."));
        if (emi.getStatus() == EmiStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "EMI_ALREADY_PAID",
                    "This EMI installment is already marked PAID.");
        }

        payment.setRazorpayPaymentId(req.razorpayPaymentId().trim());
        payment.setRazorpaySignature(req.razorpaySignature().trim());
        payment.setStatus(PaymentStatus.VERIFIED);
        payment.setPaidAt(LocalDateTime.now());
        payment.setVerificationNote("Verified via Razorpay HMAC-SHA256 signature.");
        payment = paymentRepository.save(payment);

        markEmiAndLoanPaid(emi, payment);

        auditLogService.log(
                currentUser != null ? currentUser.id() : payment.getFarmer().getId(),
                currentUser != null ? currentUser.email() : payment.getFarmer().getEmail(),
                "PAYMENT_VERIFIED", "PAYMENT", payment.getId(),
                "Verified Razorpay payment " + payment.getRazorpayPaymentId()
                        + " receipt=" + payment.getReceiptNo() + " amount=" + payment.getAmount()
        );
        return toDto(payment);
    }

    /**
     * Admin-only verified offline collection (Cash/UPI/NEFT/Cheque) with mandatory unique reference.
     */
    @Transactional
    public PaymentResponse recordVerifiedManualPayment(CurrentUser admin, ManualPaymentRequest req) {
        if (req.paymentMethod() == PaymentMethod.RAZORPAY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_METHOD",
                    "Razorpay payments must go through order creation and signature verification.");
        }
        String ref = req.externalReference().trim();
        if (paymentRepository.existsByExternalReference(ref)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_REFERENCE",
                    "A payment with reference '" + ref + "' already exists.");
        }

        EmiSchedule emi = emiScheduleRepository.findByIdForUpdate(req.emiScheduleId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EMI installment not found."));
        if (emi.getStatus() == EmiStatus.PAID
                || paymentRepository.existsByEmiScheduleIdAndStatus(emi.getId(), PaymentStatus.VERIFIED)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMI_ALREADY_PAID",
                    "Installment #" + emi.getInstallmentNo() + " is already paid.");
        }

        User verifier = userRepository.findById(admin.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Admin user not found."));
        LoanAccount loan = emi.getLoanAccount();
        BigDecimal payable = emi.getEmiAmount().add(emi.getLateFee()).setScale(2, RoundingMode.HALF_UP);

        Payment payment = new Payment();
        payment.setReceiptNo(generateReceiptNo());
        payment.setLoanAccount(loan);
        payment.setEmiSchedule(emi);
        payment.setFarmer(loan.getFarmer());
        payment.setAmount(payable);
        payment.setPaymentMethod(req.paymentMethod());
        payment.setExternalReference(ref);
        payment.setStatus(PaymentStatus.VERIFIED);
        payment.setVerifiedBy(verifier);
        payment.setVerificationNote(req.verificationNote() != null && !req.verificationNote().isBlank()
                ? req.verificationNote().trim() : "Verified by admin (" + req.paymentMethod() + ")");
        payment.setPaidAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        markEmiAndLoanPaid(emi, payment);

        auditLogService.log(admin.id(), admin.email(), "MANUAL_PAYMENT_VERIFIED", "PAYMENT", payment.getId(),
                "Recorded verified " + req.paymentMethod() + " payment ref=" + ref
                        + " receipt=" + payment.getReceiptNo() + " amount=" + payable);
        return toDto(payment);
    }

    private void markEmiAndLoanPaid(EmiSchedule emi, Payment payment) {
        emi.setStatus(EmiStatus.PAID);
        emi.setPaidAt(payment.getPaidAt());
        emiScheduleRepository.save(emi);

        LoanAccount loan = emi.getLoanAccount();
        BigDecimal newPaid = loan.getTotalPaid().add(emi.getEmiAmount()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newOutstanding = loan.getTotalRepayment().subtract(newPaid).setScale(2, RoundingMode.HALF_UP);
        if (newOutstanding.compareTo(BigDecimal.ZERO) < 0) {
            newOutstanding = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        loan.setTotalPaid(newPaid);
        loan.setOutstandingBalance(newOutstanding);

        long remaining = emiScheduleRepository.countByLoanAccountIdAndStatusNot(loan.getId(), EmiStatus.PAID);
        if (remaining == 0) {
            loan.setStatus(LoanAccountStatus.CLOSED);
        } else {
            boolean hasOverdue = emiScheduleRepository.findByLoanAccountIdOrderByInstallmentNoAsc(loan.getId())
                    .stream().anyMatch(e -> e.getStatus() == EmiStatus.OVERDUE);
            loan.setStatus(hasOverdue ? LoanAccountStatus.OVERDUE : LoanAccountStatus.ACTIVE);
        }
        loanAccountRepository.save(loan);

        notificationService.notify(
                loan.getFarmer(),
                NotificationType.PAYMENT_SUCCESS,
                "Payment Received! Receipt " + payment.getReceiptNo(),
                "We verified your payment of Rs. " + payment.getAmount() + " for EMI #"
                        + emi.getInstallmentNo() + " of loan " + loan.getLoanAccountNo()
                        + ". Remaining balance: Rs. " + loan.getOutstandingBalance() + ".",
                "PAYMENT",
                payment.getId(),
                true
        );
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getFarmerPayments(Long farmerId) {
        return paymentRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId).stream()
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listAllPayments() {
        return paymentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentReceipt(CurrentUser currentUser, Long paymentId) {
        Payment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment record not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, p.getFarmer().getId());
        return toDto(p);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByOrderId(String orderId) {
        Payment p = paymentRepository.findByRazorpayOrderId(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));
        return toDto(p);
    }

    @Transactional(readOnly = true)
    public String buildCheckoutHtml(String orderId) {
        Payment p = paymentRepository.findByRazorpayOrderId(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment order not found."));
        if (!razorpayClient.isConfigured()) {
            return "<html><body style='font-family:Segoe UI;padding:40px;background:#faf8f2;'>"
                    + "<h2 style='color:#9b2226;'>Razorpay is not configured</h2>"
                    + "<p>Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in backend configuration.</p></body></html>";
        }
        long amountPaise = p.getAmount().multiply(new BigDecimal("100")).longValueExact();
        String farmerName = escapeHtml(p.getFarmer().getFullName());
        String farmerEmail = escapeHtml(p.getFarmer().getEmail());
        String farmerPhone = escapeHtml(p.getFarmer().getPhone());
        String company = escapeHtml(razorpayClient.getCompanyName());
        String keyId = escapeHtml(razorpayClient.getPublicKeyId());
        String desc = escapeHtml("EMI #" + p.getEmiSchedule().getInstallmentNo() + " - " + p.getLoanAccount().getLoanAccountNo());

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8"/>
                  <title>KrishiSetu - Razorpay Checkout</title>
                  <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
                  <style>
                    body { font-family: 'Segoe UI', sans-serif; background: #FAF8F2; color: #1B4332; display:flex; align-items:center; justify-content:center; min-height:100vh; margin:0; }
                    .card { background:#fff; border-radius:16px; padding:36px; max-width:460px; width:90%; box-shadow:0 10px 30px rgba(27,67,50,0.12); text-align:center; }
                    h1 { margin:0 0 8px; font-size:24px; color:#1B4332; }
                    .amt { font-size:32px; font-weight:700; color:#2D6A4F; margin:16px 0; }
                    .meta { font-size:14px; color:#52615B; margin-bottom:24px; line-height:1.6; }
                    button { background:#2D6A4F; color:#fff; border:none; border-radius:10px; padding:14px 28px; font-size:16px; font-weight:600; cursor:pointer; width:100%; }
                    button:hover { background:#1B4332; }
                    .msg { margin-top:18px; font-weight:600; padding:12px; border-radius:8px; display:none; }
                    .ok { background:#D8F3DC; color:#1B4332; display:block; }
                    .err { background:#FDE8E8; color:#9B1C1C; display:block; }
                  </style>
                </head>
                <body>
                  <div class="card">
                    <h1>%s</h1>
                    <div class="meta">%s<br/>Receipt: %s<br/>Order: %s</div>
                    <div class="amt">Rs. %s</div>
                    <button id="payBtn">Pay Securely with Razorpay (TEST)</button>
                    <div id="status" class="msg"></div>
                  </div>
                  <script>
                    const options = {
                      key: "%s",
                      amount: "%d",
                      currency: "%s",
                      name: "%s",
                      description: "%s",
                      order_id: "%s",
                      prefill: { name: "%s", email: "%s", contact: "%s" },
                      theme: { color: "#1B4332" },
                      handler: async function (response) {
                        const statusEl = document.getElementById('status');
                        statusEl.className = 'msg ok';
                        statusEl.textContent = 'Verifying payment signature with server...';
                        try {
                          const res = await fetch('/api/payments/razorpay/browser-verify', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                              razorpayOrderId: response.razorpay_order_id,
                              razorpayPaymentId: response.razorpay_payment_id,
                              razorpaySignature: response.razorpay_signature
                            })
                          });
                          const data = await res.json();
                          if (res.ok && data.success) {
                            statusEl.className = 'msg ok';
                            statusEl.textContent = 'Payment VERIFIED! Receipt: ' + data.data.receiptNo + '. You can return to the desktop app and click Refresh.';
                            document.getElementById('payBtn').style.display = 'none';
                          } else {
                            statusEl.className = 'msg err';
                            statusEl.textContent = 'Verification failed: ' + (data.message || 'Unknown error');
                          }
                        } catch (err) {
                          statusEl.className = 'msg err';
                          statusEl.textContent = 'Network error while verifying payment.';
                        }
                      }
                    };
                    const rzp = new Razorpay(options);
                    document.getElementById('payBtn').onclick = () => rzp.open();
                  </script>
                </body>
                </html>
                """.formatted(
                company, desc, escapeHtml(p.getReceiptNo()), escapeHtml(orderId),
                p.getAmount().toPlainString(),
                keyId, amountPaise, escapeHtml(razorpayClient.getCurrency()),
                company, desc, escapeHtml(orderId),
                farmerName, farmerEmail, farmerPhone
        );
    }

    private PaymentResponse toDto(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getReceiptNo(),
                p.getLoanAccount().getId(),
                p.getLoanAccount().getLoanAccountNo(),
                p.getEmiSchedule().getId(),
                p.getEmiSchedule().getInstallmentNo(),
                p.getFarmer().getId(),
                p.getFarmer().getFullName(),
                p.getFarmer().getEmail(),
                p.getAmount(),
                p.getPaymentMethod(),
                p.getRazorpayOrderId(),
                p.getRazorpayPaymentId(),
                p.getExternalReference(),
                p.getStatus(),
                p.getVerifiedBy() != null ? p.getVerifiedBy().getFullName() : null,
                p.getVerificationNote(),
                p.getPaidAt(),
                p.getCreatedAt()
        );
    }

    private String generateReceiptNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        int rand = ThreadLocalRandom.current().nextInt(10000, 99999);
        return "RCPT-" + datePart + "-" + rand;
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
