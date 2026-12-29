
package in.farmerloan;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class Api {

    private final LoanRepo loans;
    private final PaymentRepo payments;

    public Api(LoanRepo loans, PaymentRepo payments) {
        this.loans = loans;
        this.payments = payments;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "UP",
                "database", "CONNECTED"
        );
    }

    @GetMapping("/loans")
    public List<Loan> allLoans() {
        return loans.findAllByOrderByIdDesc();
    }

    @PostMapping("/loans")
    public ResponseEntity<?> addLoan(@RequestBody Loan loan) {

        if (loan == null ||
                loan.farmerName == null || loan.farmerName.isBlank() ||
                loan.phone == null || !loan.phone.matches("[0-9]{10}") ||
                loan.village == null || loan.village.isBlank() ||
                loan.purpose == null || loan.purpose.isBlank() ||
                loan.amount == null ||
                loan.amount.compareTo(new BigDecimal("1000")) < 0 ||
                loan.tenureMonths == null ||
                loan.tenureMonths < 1 ||
                loan.tenureMonths > 120) {

            return ResponseEntity.badRequest().body(
                    Map.of("error", "Please enter valid loan details.")
            );
        }

        loan.id = null;
        loan.status = "PENDING";
        loan.applicationDate = LocalDate.now();

        return ResponseEntity.status(201).body(loans.save(loan));
    }

    @PatchMapping("/loans/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        String status = body == null ? null : body.get("status");

        if (status == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Status is required.")
            );
        }

        status = status.trim().toUpperCase();

        if (!List.of("APPROVED", "REJECTED", "PENDING").contains(status)) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Invalid application status.")
            );
        }

        final String finalStatus = status;

        return loans.findById(id)
                .<ResponseEntity<?>>map(loan -> {
                    loan.status = finalStatus;
                    return ResponseEntity.ok(loans.save(loan));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/payments")
    public List<Payment> allPayments() {
        return payments.findAll();
    }

    @PostMapping("/payments")
    public ResponseEntity<?> addPayment(
            @RequestBody Map<String, String> body) {

        try {
            if (body == null || body.get("loanId") == null ||
                    body.get("amount") == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Loan ID and amount are required.")
                );
            }

            Long loanId = Long.valueOf(body.get("loanId"));

            Loan loan = loans.findById(loanId).orElse(null);

            if (loan == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Loan ID not found.")
                );
            }

            BigDecimal amount = new BigDecimal(body.get("amount"));

            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Payment must be greater than zero.")
                );
            }

            Payment payment = new Payment();
            payment.loan = loan;
            payment.amount = amount;

            String date = body.get("paymentDate");

            payment.paymentDate = (date == null || date.isBlank())
                    ? LocalDate.now()
                    : LocalDate.parse(date);

            String method = body.get("method");
            payment.method = (method == null || method.isBlank())
                    ? "Cash"
                    : method;

            return ResponseEntity.status(201).body(
                    payments.save(payment)
            );

        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Check loan ID, amount and payment date.")
            );
        }
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {

        List<Loan> all = loans.findAll();

        long approved = all.stream()
                .filter(x -> "APPROVED".equals(x.status))
                .count();

        long pending = all.stream()
                .filter(x -> "PENDING".equals(x.status))
                .count();

        long rejected = all.stream()
                .filter(x -> "REJECTED".equals(x.status))
                .count();

        BigDecimal approvedAmount = all.stream()
                .filter(x -> "APPROVED".equals(x.status))
                .map(x -> x.amount == null ? BigDecimal.ZERO : x.amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return Map.of(
                "totalApplications", all.size(),
                "approved", approved,
                "pending", pending,
                "rejected", rejected,
                "approvedAmount", approvedAmount
        );
    }
}
