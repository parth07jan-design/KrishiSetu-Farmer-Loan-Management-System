package com.krishisetu.backend.repository;

import com.krishisetu.backend.entity.EmiSchedule;
import com.krishisetu.backend.entity.EmiStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmiScheduleRepository extends JpaRepository<EmiSchedule, Long> {
    List<EmiSchedule> findByLoanAccountIdOrderByInstallmentNoAsc(Long loanAccountId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EmiSchedule e WHERE e.id = :id")
    Optional<EmiSchedule> findByIdForUpdate(@Param("id") Long id);

    List<EmiSchedule> findByStatusAndDueDateBefore(EmiStatus status, LocalDate date);
    List<EmiSchedule> findByStatusOrderByDueDateAsc(EmiStatus status);
    List<EmiSchedule> findByStatusAndDueDateBetweenOrderByDueDateAsc(EmiStatus status, LocalDate from, LocalDate to);
    long countByLoanAccountIdAndStatusNot(Long loanAccountId, EmiStatus status);
    long countByStatus(EmiStatus status);

    @Query("SELECT e FROM EmiSchedule e WHERE e.loanAccount.farmer.id = :farmerId AND e.status <> 'PAID' ORDER BY e.dueDate ASC")
    List<EmiSchedule> findUpcomingForFarmer(@Param("farmerId") Long farmerId);

    @Query("SELECT COALESCE(SUM(e.emiAmount + e.lateFee), 0) FROM EmiSchedule e WHERE e.status = 'OVERDUE'")
    BigDecimal sumOverdueAmount();
}
