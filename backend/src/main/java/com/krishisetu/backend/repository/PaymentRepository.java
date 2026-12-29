package com.krishisetu.backend.repository;

import com.krishisetu.backend.entity.Payment;
import com.krishisetu.backend.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    List<Payment> findByLoanAccountIdOrderByCreatedAtDesc(Long loanAccountId);
    List<Payment> findAllByOrderByCreatedAtDesc();
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);
    Optional<Payment> findByExternalReference(String externalReference);
    Optional<Payment> findByReceiptNo(String receiptNo);
    boolean existsByEmiScheduleIdAndStatus(Long emiScheduleId, PaymentStatus status);
    boolean existsByRazorpayPaymentId(String razorpayPaymentId);
    boolean existsByExternalReference(String externalReference);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'VERIFIED'")
    BigDecimal sumVerifiedAmount();

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'VERIFIED' AND p.paidAt BETWEEN :start AND :end")
    BigDecimal sumVerifiedAmountBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
