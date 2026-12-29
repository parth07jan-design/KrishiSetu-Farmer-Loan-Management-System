package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.EmiDtos.EmiCalculationResponse;
import com.krishisetu.backend.dto.EmiDtos.EmiScheduleRow;
import com.krishisetu.backend.dto.LoanDtos.*;
import com.krishisetu.backend.entity.*;
import com.krishisetu.backend.exception.ApiException;
import com.krishisetu.backend.repository.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class LoanService {

    private final LoanApplicationRepository applicationRepository;
    private final LoanDocumentRepository documentRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final UserRepository userRepository;
    private final EmiCalculatorService emiCalculatorService;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public LoanService(LoanApplicationRepository applicationRepository,
                       LoanDocumentRepository documentRepository,
                       LoanAccountRepository loanAccountRepository,
                       EmiScheduleRepository emiScheduleRepository,
                       UserRepository userRepository,
                       EmiCalculatorService emiCalculatorService,
                       FileStorageService fileStorageService,
                       NotificationService notificationService,
                       AuditLogService auditLogService) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.loanAccountRepository = loanAccountRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.userRepository = userRepository;
        this.emiCalculatorService = emiCalculatorService;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    public List<LoanTypeInfo> listLoanTypes() {
        return Arrays.stream(LoanType.values())
                .map(t -> new LoanTypeInfo(t, t.getLabelEn(), t.getLabelHi(), t.getDefaultInterestRate()))
                .toList();
    }

    @Transactional
    public LoanApplicationResponse applyForLoan(Long farmerId, CreateLoanApplicationRequest req) {
        User farmer = userRepository.findById(farmerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Farmer not found."));

        LoanApplication app = new LoanApplication();
        app.setApplicationNo(generateNumber("APP"));
        app.setFarmer(farmer);
        app.setLoanType(req.loanType());
        app.setRequestedAmount(req.requestedAmount());
        app.setTenureMonths(req.tenureMonths());
        app.setInterestRate(req.loanType().getDefaultInterestRate());
        app.setPurpose(req.purpose().trim());
        app.setHarvestSeason(clean(req.harvestSeason()));
        app.setCollateralDetails(clean(req.collateralDetails()));
        app.setStatus(LoanApplicationStatus.PENDING);

        app = applicationRepository.save(app);

        notificationService.notify(
                farmer,
                NotificationType.APPLICATION_SUBMITTED,
                "Loan Application Submitted (" + app.getApplicationNo() + ")",
                "Your " + app.getLoanType().getLabelEn() + " application for Rs. " + app.getRequestedAmount()
                        + " (" + app.getTenureMonths() + " months) has been submitted for admin review.",
                "LOAN_APPLICATION",
                app.getId(),
                true
        );
        notificationService.notifyAllAdmins(
                NotificationType.APPLICATION_SUBMITTED,
                "New Loan Application: " + app.getApplicationNo(),
                farmer.getFullName() + " applied for Rs. " + app.getRequestedAmount() + " (" + app.getLoanType().getLabelEn() + ").",
                "LOAN_APPLICATION",
                app.getId()
        );
        auditLogService.log(farmer.getId(), farmer.getEmail(), "LOAN_APPLY", "LOAN_APPLICATION", app.getId(),
                "Applied for " + app.getLoanType() + " amount=" + app.getRequestedAmount());

        return toApplicationDto(app, true);
    }

    @Transactional
    public LoanDocumentResponse uploadDocument(CurrentUser currentUser, Long applicationId, String docType, MultipartFile file) {
        LoanApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan application not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, app.getFarmer().getId());

        if (app.getStatus() == LoanApplicationStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot upload documents to a rejected application.");
        }

        FileStorageService.StoredFile stored = fileStorageService.store(file);
        User uploader = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        LoanDocument doc = new LoanDocument();
        doc.setApplication(app);
        doc.setUploadedBy(uploader);
        doc.setDocType((docType == null || docType.isBlank()) ? "SUPPORTING_DOCUMENT" : docType.trim().toUpperCase());
        doc.setOriginalFilename(stored.sanitizedOriginalName());
        doc.setStoredFilename(stored.storedFilename());
        doc.setContentType(stored.contentType());
        doc.setFileSizeBytes(stored.sizeBytes());
        doc = documentRepository.save(doc);

        auditLogService.log(currentUser.id(), currentUser.email(), "DOCUMENT_UPLOAD", "LOAN_DOCUMENT", doc.getId(),
                "Uploaded " + doc.getDocType() + " (" + doc.getOriginalFilename() + ") for " + app.getApplicationNo());

        return toDocDto(doc);
    }

    @Transactional(readOnly = true)
    public List<LoanDocumentResponse> listDocuments(CurrentUser currentUser, Long applicationId) {
        LoanApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan application not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, app.getFarmer().getId());
        return documentRepository.findByApplicationIdOrderByUploadedAtDesc(applicationId).stream()
                .map(this::toDocDto).toList();
    }

    public record DownloadedDocument(LoanDocument metadata, Resource resource) {}

    @Transactional(readOnly = true)
    public DownloadedDocument downloadDocument(CurrentUser currentUser, Long documentId) {
        LoanDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, doc.getApplication().getFarmer().getId());
        return new DownloadedDocument(doc, fileStorageService.loadAsResource(doc.getStoredFilename()));
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> getMyApplications(Long farmerId) {
        return applicationRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId).stream()
                .map(a -> toApplicationDto(a, false)).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> listAllApplications(LoanApplicationStatus status) {
        List<LoanApplication> list = (status != null)
                ? applicationRepository.findByStatusOrderByCreatedAtDesc(status)
                : applicationRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(a -> toApplicationDto(a, false)).toList();
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getApplicationById(CurrentUser currentUser, Long applicationId) {
        LoanApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan application not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, app.getFarmer().getId());
        return toApplicationDto(app, true);
    }

    @Transactional
    public LoanAccountResponse approveApplication(CurrentUser admin, Long applicationId, LoanDecisionRequest req) {
        LoanApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan application not found."));

        if (app.getStatus() == LoanApplicationStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_APPROVED", "This application has already been approved.");
        }
        if (app.getStatus() == LoanApplicationStatus.REJECTED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REJECTED", "Cannot approve a rejected application.");
        }

        User reviewer = userRepository.findById(admin.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Admin user not found."));

        BigDecimal sanctioned = (req.sanctionedAmount() != null) ? req.sanctionedAmount() : app.getRequestedAmount();
        BigDecimal rate = (req.interestRate() != null) ? req.interestRate() : app.getInterestRate();
        LocalDate disbursedDate = LocalDate.now();
        LocalDate firstEmiDate = (req.firstEmiDate() != null) ? req.firstEmiDate() : disbursedDate.plusMonths(1);

        EmiCalculationResponse calc = emiCalculatorService.calculate(
                sanctioned, rate, app.getTenureMonths(), firstEmiDate);

        app.setStatus(LoanApplicationStatus.APPROVED);
        app.setSanctionedAmount(sanctioned);
        app.setInterestRate(rate);
        app.setAdminRemarks(req.remarks().trim());
        app.setReviewedBy(reviewer);
        app.setReviewedAt(LocalDateTime.now());
        applicationRepository.save(app);

        LoanAccount account = new LoanAccount();
        account.setLoanAccountNo(generateNumber("LN"));
        account.setApplication(app);
        account.setFarmer(app.getFarmer());
        account.setPrincipalAmount(sanctioned);
        account.setInterestRate(rate);
        account.setTenureMonths(app.getTenureMonths());
        account.setMonthlyEmi(calc.monthlyEmi());
        account.setTotalInterest(calc.totalInterest());
        account.setTotalRepayment(calc.totalRepayment());
        account.setOutstandingBalance(calc.totalRepayment());
        account.setTotalPaid(BigDecimal.ZERO);
        account.setDisbursedDate(disbursedDate);
        account.setFirstEmiDate(firstEmiDate);
        account.setMaturityDate(firstEmiDate.plusMonths(app.getTenureMonths() - 1L));
        account.setStatus(LoanAccountStatus.ACTIVE);
        account = loanAccountRepository.save(account);

        for (EmiScheduleRow row : calc.schedule()) {
            EmiSchedule emi = new EmiSchedule();
            emi.setLoanAccount(account);
            emi.setInstallmentNo(row.installmentNo());
            emi.setDueDate(row.dueDate());
            emi.setOpeningBalance(row.openingBalance());
            emi.setEmiAmount(row.emiAmount());
            emi.setPrincipalComponent(row.principalComponent());
            emi.setInterestComponent(row.interestComponent());
            emi.setClosingBalance(row.closingBalance());
            emi.setLateFee(BigDecimal.ZERO);
            emi.setStatus(EmiStatus.PENDING);
            emiScheduleRepository.save(emi);
        }

        notificationService.notify(
                app.getFarmer(),
                NotificationType.LOAN_APPROVED,
                "Loan Approved! Account " + account.getLoanAccountNo(),
                "Congratulations! Your application " + app.getApplicationNo() + " has been approved for Rs. "
                        + sanctioned + " at " + rate + "% p.a. Monthly EMI: Rs. " + calc.monthlyEmi()
                        + ". First EMI due on " + firstEmiDate + ". Remarks: " + app.getAdminRemarks(),
                "LOAN_ACCOUNT",
                account.getId(),
                true
        );
        auditLogService.log(admin.id(), admin.email(), "LOAN_APPROVE", "LOAN_ACCOUNT", account.getId(),
                "Approved " + app.getApplicationNo() + " -> " + account.getLoanAccountNo()
                        + " amount=" + sanctioned + " rate=" + rate);

        return toLoanAccountDto(account);
    }

    @Transactional
    public LoanApplicationResponse rejectApplication(CurrentUser admin, Long applicationId, LoanDecisionRequest req) {
        LoanApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan application not found."));

        if (app.getStatus() == LoanApplicationStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_APPROVED", "Cannot reject an already approved application.");
        }
        if (app.getStatus() == LoanApplicationStatus.REJECTED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REJECTED", "Application is already rejected.");
        }

        User reviewer = userRepository.findById(admin.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Admin user not found."));

        app.setStatus(LoanApplicationStatus.REJECTED);
        app.setAdminRemarks(req.remarks().trim());
        app.setReviewedBy(reviewer);
        app.setReviewedAt(LocalDateTime.now());
        app = applicationRepository.save(app);

        notificationService.notify(
                app.getFarmer(),
                NotificationType.LOAN_REJECTED,
                "Loan Application Update (" + app.getApplicationNo() + ")",
                "Your loan application " + app.getApplicationNo() + " was not approved. Reason: "
                        + app.getAdminRemarks() + ". You may update your documents and apply again.",
                "LOAN_APPLICATION",
                app.getId(),
                true
        );
        auditLogService.log(admin.id(), admin.email(), "LOAN_REJECT", "LOAN_APPLICATION", app.getId(),
                "Rejected " + app.getApplicationNo() + " remarks=" + app.getAdminRemarks());

        return toApplicationDto(app, true);
    }

    @Transactional(readOnly = true)
    public List<LoanAccountResponse> getFarmerLoans(Long farmerId) {
        return loanAccountRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId).stream()
                .map(this::toLoanAccountDto).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanAccountResponse> listAllLoans() {
        return loanAccountRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toLoanAccountDto).toList();
    }

    @Transactional(readOnly = true)
    public LoanAccountResponse getLoanById(CurrentUser currentUser, Long loanAccountId) {
        LoanAccount account = loanAccountRepository.findById(loanAccountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan account not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, account.getFarmer().getId());
        return toLoanAccountDto(account);
    }

    @Transactional(readOnly = true)
    public List<EmiScheduleItemResponse> getEmiSchedule(CurrentUser currentUser, Long loanAccountId) {
        LoanAccount account = loanAccountRepository.findById(loanAccountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan account not found."));
        SecurityUtil.requireOwnerOrAdmin(currentUser, account.getFarmer().getId());
        return emiScheduleRepository.findByLoanAccountIdOrderByInstallmentNoAsc(loanAccountId).stream()
                .map(this::toEmiDto).toList();
    }

    @Transactional(readOnly = true)
    public List<EmiScheduleItemResponse> getOverdueEmis() {
        return emiScheduleRepository.findByStatusOrderByDueDateAsc(EmiStatus.OVERDUE).stream()
                .map(this::toEmiDto).toList();
    }

    @Transactional
    public LoanAccountResponse updateLoanStatus(CurrentUser admin, Long loanAccountId, String statusStr, String remarks) {
        LoanAccount account = loanAccountRepository.findById(loanAccountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan account not found."));
        LoanAccountStatus next;
        try {
            next = LoanAccountStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid loan status: " + statusStr);
        }
        account.setStatus(next);
        account = loanAccountRepository.save(account);
        auditLogService.log(admin.id(), admin.email(), "LOAN_STATUS_UPDATE", "LOAN_ACCOUNT", account.getId(),
                "Updated " + account.getLoanAccountNo() + " status to " + next + ". Remarks: " + (remarks != null ? remarks : ""));
        return toLoanAccountDto(account);
    }

    private LoanApplicationResponse toApplicationDto(LoanApplication a, boolean includeDocs) {
        List<LoanDocumentResponse> docs = includeDocs
                ? documentRepository.findByApplicationIdOrderByUploadedAtDesc(a.getId()).stream().map(this::toDocDto).toList()
                : List.of();
        int docCount = includeDocs ? docs.size() : (int) documentRepository.countByApplicationId(a.getId());
        LoanAccount acct = loanAccountRepository.findByApplicationId(a.getId()).orElse(null);

        return new LoanApplicationResponse(
                a.getId(),
                a.getApplicationNo(),
                a.getFarmer().getId(),
                a.getFarmer().getFullName(),
                a.getFarmer().getEmail(),
                a.getFarmer().getPhone(),
                a.getLoanType(),
                a.getRequestedAmount(),
                a.getSanctionedAmount(),
                a.getTenureMonths(),
                a.getInterestRate(),
                a.getPurpose(),
                a.getHarvestSeason(),
                a.getCollateralDetails(),
                a.getStatus(),
                a.getAdminRemarks(),
                a.getReviewedBy() != null ? a.getReviewedBy().getFullName() : null,
                a.getReviewedAt(),
                docCount,
                docs,
                acct != null ? acct.getId() : null,
                acct != null ? acct.getLoanAccountNo() : null,
                a.getCreatedAt()
        );
    }

    public LoanAccountResponse toLoanAccountDto(LoanAccount l) {
        List<EmiSchedule> emis = emiScheduleRepository.findByLoanAccountIdOrderByInstallmentNoAsc(l.getId());
        int paid = 0, pending = 0, overdue = 0;
        LocalDate nextDue = null;
        BigDecimal nextAmt = null;
        for (EmiSchedule e : emis) {
            if (e.getStatus() == EmiStatus.PAID) paid++;
            else if (e.getStatus() == EmiStatus.OVERDUE) {
                overdue++;
                if (nextDue == null) {
                    nextDue = e.getDueDate();
                    nextAmt = e.getEmiAmount().add(e.getLateFee());
                }
            } else {
                pending++;
                if (nextDue == null) {
                    nextDue = e.getDueDate();
                    nextAmt = e.getEmiAmount().add(e.getLateFee());
                }
            }
        }
        return new LoanAccountResponse(
                l.getId(),
                l.getLoanAccountNo(),
                l.getApplication().getId(),
                l.getApplication().getApplicationNo(),
                l.getApplication().getLoanType(),
                l.getFarmer().getId(),
                l.getFarmer().getFullName(),
                l.getFarmer().getEmail(),
                l.getFarmer().getPhone(),
                l.getPrincipalAmount(),
                l.getInterestRate(),
                l.getTenureMonths(),
                l.getMonthlyEmi(),
                l.getTotalInterest(),
                l.getTotalRepayment(),
                l.getOutstandingBalance(),
                l.getTotalPaid(),
                l.getDisbursedDate(),
                l.getFirstEmiDate(),
                l.getMaturityDate(),
                l.getStatus(),
                paid, pending, overdue,
                nextDue, nextAmt,
                l.getCreatedAt()
        );
    }

    public EmiScheduleItemResponse toEmiDto(EmiSchedule e) {
        long daysOverdue = 0;
        if (e.getStatus() != EmiStatus.PAID && e.getDueDate().isBefore(LocalDate.now())) {
            daysOverdue = ChronoUnit.DAYS.between(e.getDueDate(), LocalDate.now());
        }
        return new EmiScheduleItemResponse(
                e.getId(),
                e.getLoanAccount().getId(),
                e.getLoanAccount().getLoanAccountNo(),
                e.getLoanAccount().getFarmer().getId(),
                e.getLoanAccount().getFarmer().getFullName(),
                e.getLoanAccount().getFarmer().getPhone(),
                e.getLoanAccount().getFarmer().getEmail(),
                e.getInstallmentNo(),
                e.getDueDate(),
                e.getOpeningBalance(),
                e.getEmiAmount(),
                e.getPrincipalComponent(),
                e.getInterestComponent(),
                e.getClosingBalance(),
                e.getLateFee(),
                e.getEmiAmount().add(e.getLateFee()),
                e.getStatus(),
                e.getPaidAt(),
                daysOverdue
        );
    }

    private LoanDocumentResponse toDocDto(LoanDocument d) {
        return new LoanDocumentResponse(
                d.getId(),
                d.getApplication().getId(),
                d.getDocType(),
                d.getOriginalFilename(),
                d.getContentType(),
                d.getFileSizeBytes(),
                d.getUploadedAt()
        );
    }

    private String clean(String v) {
        if (v == null || v.isBlank()) return null;
        return v.trim();
    }

    private String generateNumber(String prefix) {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return prefix + "-" + datePart + "-" + rand;
    }
}
