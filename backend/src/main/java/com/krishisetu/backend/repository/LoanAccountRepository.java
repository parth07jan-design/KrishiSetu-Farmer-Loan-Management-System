package com.krishisetu.backend.repository;

import com.krishisetu.backend.entity.LoanAccount;
import com.krishisetu.backend.entity.LoanAccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface LoanAccountRepository extends JpaRepository<LoanAccount, Long> {
    List<LoanAccount> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    List<LoanAccount> findAllByOrderByCreatedAtDesc();
    Optional<LoanAccount> findByApplicationId(Long applicationId);
    Optional<LoanAccount> findByLoanAccountNo(String loanAccountNo);
    long countByStatus(LoanAccountStatus status);

    @Query("SELECT COALESCE(SUM(l.principalAmount), 0) FROM LoanAccount l")
    BigDecimal sumPrincipalDisbursed();

    @Query("SELECT COALESCE(SUM(l.outstandingBalance), 0) FROM LoanAccount l WHERE l.status <> 'CLOSED'")
    BigDecimal sumOutstandingBalance();

    @Query("SELECT COALESCE(SUM(l.totalPaid), 0) FROM LoanAccount l")
    BigDecimal sumTotalCollected();
}
