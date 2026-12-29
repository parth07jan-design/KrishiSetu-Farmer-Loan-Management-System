package com.krishisetu.backend.repository;

import com.krishisetu.backend.entity.LoanDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LoanDocumentRepository extends JpaRepository<LoanDocument, Long> {
    List<LoanDocument> findByApplicationIdOrderByUploadedAtDesc(Long applicationId);
    long countByApplicationId(Long applicationId);
}
