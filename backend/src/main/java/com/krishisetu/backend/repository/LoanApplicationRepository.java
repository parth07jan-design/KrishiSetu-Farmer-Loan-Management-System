package com.krishisetu.backend.repository;

import com.krishisetu.backend.entity.LoanApplication;
import com.krishisetu.backend.entity.LoanApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    List<LoanApplication> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    List<LoanApplication> findByStatusOrderByCreatedAtDesc(LoanApplicationStatus status);
    List<LoanApplication> findAllByOrderByCreatedAtDesc();
    Optional<LoanApplication> findByApplicationNo(String applicationNo);
    long countByStatus(LoanApplicationStatus status);
    long countByFarmerIdAndStatus(Long farmerId, LoanApplicationStatus status);
}
