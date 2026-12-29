package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.AdminDtos.*;
import com.krishisetu.backend.entity.*;
import com.krishisetu.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminReportService {

    private final UserRepository userRepository;
    private final LoanApplicationRepository applicationRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppSettingRepository settingRepository;
    private final LoanService loanService;

    public AdminReportService(UserRepository userRepository,
                              LoanApplicationRepository applicationRepository,
                              LoanAccountRepository loanAccountRepository,
                              EmiScheduleRepository emiScheduleRepository,
                              PaymentRepository paymentRepository,
                              NotificationRepository notificationRepository,
                              AuditLogRepository auditLogRepository,
                              AppSettingRepository settingRepository,
                              LoanService loanService) {
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.loanAccountRepository = loanAccountRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.paymentRepository = paymentRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.settingRepository = settingRepository;
        this.loanService = loanService;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getAdminDashboardStats() {
        long totalFarmers = userRepository.countByRole(Role.FARMER);
        long pending = applicationRepository.countByStatus(LoanApplicationStatus.PENDING);
        long approved = applicationRepository.countByStatus(LoanApplicationStatus.APPROVED);
        long rejected = applicationRepository.countByStatus(LoanApplicationStatus.REJECTED);
        long underReview = applicationRepository.countByStatus(LoanApplicationStatus.UNDER_REVIEW);

        long activeLoans = loanAccountRepository.countByStatus(LoanAccountStatus.ACTIVE);
        long closedLoans = loanAccountRepository.countByStatus(LoanAccountStatus.CLOSED);
        long overdueLoans = loanAccountRepository.countByStatus(LoanAccountStatus.OVERDUE);
        long overdueEmis = emiScheduleRepository.countByStatus(EmiStatus.OVERDUE);

        BigDecimal disbursed = loanAccountRepository.sumPrincipalDisbursed();
        BigDecimal outstanding = loanAccountRepository.sumOutstandingBalance();
        BigDecimal collected = paymentRepository.sumVerifiedAmount();
        BigDecimal overdueAmt = emiScheduleRepository.sumOverdueAmount();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put("PENDING", pending + underReview);
        byStatus.put("APPROVED", approved);
        byStatus.put("REJECTED", rejected);

        Map<String, BigDecimal> monthlyCollections = new LinkedHashMap<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yy");
        YearMonth current = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            LocalDateTime start = ym.atDay(1).atStartOfDay();
            LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);
            BigDecimal sum = paymentRepository.sumVerifiedAmountBetween(start, end);
            monthlyCollections.put(ym.format(fmt), sum != null ? sum : BigDecimal.ZERO);
        }

        return new DashboardStatsResponse(
                totalFarmers, pending + underReview, approved, rejected,
                activeLoans, closedLoans, overdueLoans, overdueEmis,
                disbursed, outstanding, collected, overdueAmt,
                byStatus, monthlyCollections
        );
    }

    @Transactional(readOnly = true)
    public FarmerDashboardResponse getFarmerDashboard(Long farmerId) {
        List<LoanApplication> apps = applicationRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
        List<LoanAccount> loans = loanAccountRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
        List<EmiSchedule> upcoming = emiScheduleRepository.findUpcomingForFarmer(farmerId);

        long pending = apps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.PENDING || a.getStatus() == LoanApplicationStatus.UNDER_REVIEW).count();
        long approved = apps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.APPROVED).count();
        long activeLoans = loans.stream().filter(l -> l.getStatus() == LoanAccountStatus.ACTIVE || l.getStatus() == LoanAccountStatus.OVERDUE).count();

        BigDecimal totalBorrowed = loans.stream().map(LoanAccount::getPrincipalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = loans.stream().map(LoanAccount::getTotalPaid).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = loans.stream().map(LoanAccount::getOutstandingBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        long overdueEmis = upcoming.stream().filter(e -> e.getStatus() == EmiStatus.OVERDUE || e.getDueDate().isBefore(LocalDate.now())).count();
        long unread = notificationRepository.countByUserIdAndReadFalse(farmerId);

        String nextDueDate = upcoming.isEmpty() ? null : upcoming.get(0).getDueDate().toString();
        BigDecimal nextDueAmount = upcoming.isEmpty() ? BigDecimal.ZERO : upcoming.get(0).getEmiAmount().add(upcoming.get(0).getLateFee());

        Map<String, BigDecimal> summary = new LinkedHashMap<>();
        summary.put("Paid", totalPaid);
        summary.put("Outstanding", totalOutstanding);

        return new FarmerDashboardResponse(
                apps.size(), pending, approved, activeLoans,
                totalBorrowed, totalPaid, totalOutstanding, overdueEmis, unread,
                nextDueDate, nextDueAmount, summary
        );
    }

    @Transactional(readOnly = true)
    public PortfolioReportResponse generatePortfolioReport() {
        return new PortfolioReportResponse(
                LocalDateTime.now(),
                getAdminDashboardStats(),
                loanService.listAllLoans(),
                loanService.getOverdueEmis()
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogs() {
        return auditLogRepository.findTop200ByOrderByCreatedAtDesc().stream()
                .map(a -> new AuditLogResponse(
                        a.getId(), a.getActorEmail(), a.getAction(),
                        a.getEntityType(), a.getEntityId(), a.getDetails(), a.getCreatedAt()
                )).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, String> getSettings() {
        Map<String, String> map = new LinkedHashMap<>();
        settingRepository.findAll().forEach(s -> map.put(s.getSettingKey(), s.getSettingValue()));
        return map;
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> updates) {
        if (updates != null) {
            updates.forEach((k, v) -> {
                if (k != null && !k.isBlank() && v != null) {
                    AppSetting setting = settingRepository.findById(k.trim())
                            .orElse(new AppSetting(k.trim(), v.trim(), "Admin configured setting"));
                    setting.setSettingValue(v.trim());
                    settingRepository.save(setting);
                }
            });
        }
        return getSettings();
    }
}
