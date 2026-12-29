package com.krishisetu.backend.service;

import com.krishisetu.backend.config.AppProperties;
import com.krishisetu.backend.dto.AdminDtos.ReminderRunResult;
import com.krishisetu.backend.entity.*;
import com.krishisetu.backend.repository.AppSettingRepository;
import com.krishisetu.backend.repository.EmiScheduleRepository;
import com.krishisetu.backend.repository.LoanAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReminderSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(ReminderSchedulerService.class);

    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final AppSettingRepository settingRepository;
    private final NotificationService notificationService;
    private final AppProperties appProperties;

    public ReminderSchedulerService(EmiScheduleRepository emiScheduleRepository,
                                    LoanAccountRepository loanAccountRepository,
                                    AppSettingRepository settingRepository,
                                    NotificationService notificationService,
                                    AppProperties appProperties) {
        this.emiScheduleRepository = emiScheduleRepository;
        this.loanAccountRepository = loanAccountRepository;
        this.settingRepository = settingRepository;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 8 * * *}")
    public void scheduledRun() {
        if (!isEnabled()) {
            log.debug("EMI reminder scheduler is disabled.");
            return;
        }
        ReminderRunResult result = runRemindersNow();
        log.info("EMI Reminder Job complete: markedOverdue={}, dueSoonSent={}, overdueSent={}",
                result.markedOverdueCount(), result.dueSoonRemindersSent(), result.overdueRemindersSent());
    }

    @Transactional
    public ReminderRunResult runRemindersNow() {
        LocalDate today = LocalDate.now();
        int daysBefore = getDaysBeforeDue();
        boolean sendEmail = isEmailEnabled();
        BigDecimal lateFeePct = getLateFeePercentMonthly();

        // 1. Mark newly overdue EMIs & update parent loan accounts
        List<EmiSchedule> newlyOverdue = emiScheduleRepository.findByStatusAndDueDateBefore(EmiStatus.PENDING, today);
        int markedOverdue = 0;
        for (EmiSchedule emi : newlyOverdue) {
            emi.setStatus(EmiStatus.OVERDUE);
            if (lateFeePct.compareTo(BigDecimal.ZERO) > 0 && emi.getLateFee().compareTo(BigDecimal.ZERO) == 0) {
                BigDecimal fee = emi.getEmiAmount()
                        .multiply(lateFeePct)
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                emi.setLateFee(fee);
            }
            emiScheduleRepository.save(emi);

            LoanAccount loan = emi.getLoanAccount();
            if (loan.getStatus() == LoanAccountStatus.ACTIVE) {
                loan.setStatus(LoanAccountStatus.OVERDUE);
                loanAccountRepository.save(loan);
            }
            markedOverdue++;
        }

        // 2. Upcoming EMI reminders
        LocalDate windowEnd = today.plusDays(daysBefore);
        List<EmiSchedule> upcoming = emiScheduleRepository
                .findByStatusAndDueDateBetweenOrderByDueDateAsc(EmiStatus.PENDING, today, windowEnd);
        int dueSoonSent = 0;
        int emailsAttempted = 0;
        int emailsSent = 0;

        for (EmiSchedule emi : upcoming) {
            LoanAccount loan = emi.getLoanAccount();
            String title = "Upcoming EMI Due (" + loan.getLoanAccountNo() + " #" + emi.getInstallmentNo() + ")";
            String msg = "Your EMI #" + emi.getInstallmentNo() + " of Rs. " + emi.getEmiAmount()
                    + " for loan account " + loan.getLoanAccountNo() + " is due on " + emi.getDueDate()
                    + ". Please pay on time to avoid late fees.";
            boolean created = notificationService.notifyOnceToday(
                    loan.getFarmer(), NotificationType.EMI_DUE_SOON, title, msg,
                    "EMI_SCHEDULE", emi.getId(), sendEmail);
            if (created) {
                dueSoonSent++;
                if (sendEmail) emailsAttempted++;
            }
        }

        // 3. Overdue EMI reminders
        List<EmiSchedule> overdueList = emiScheduleRepository.findByStatusOrderByDueDateAsc(EmiStatus.OVERDUE);
        int overdueSent = 0;
        for (EmiSchedule emi : overdueList) {
            LoanAccount loan = emi.getLoanAccount();
            BigDecimal total = emi.getEmiAmount().add(emi.getLateFee());
            String title = "Overdue EMI Alert (" + loan.getLoanAccountNo() + " #" + emi.getInstallmentNo() + ")";
            String msg = "Your EMI #" + emi.getInstallmentNo() + " was due on " + emi.getDueDate()
                    + ". Total payable including late fee: Rs. " + total
                    + ". Please pay immediately to keep your loan account in good standing.";
            boolean created = notificationService.notifyOnceToday(
                    loan.getFarmer(), NotificationType.EMI_OVERDUE, title, msg,
                    "EMI_SCHEDULE", emi.getId(), sendEmail);
            if (created) {
                overdueSent++;
                if (sendEmail) emailsAttempted++;
            }
        }

        return new ReminderRunResult(markedOverdue, dueSoonSent, overdueSent, emailsAttempted, emailsSent, LocalDateTime.now());
    }

    @Transactional
    public void sendManualReminderForEmi(Long emiScheduleId) {
        EmiSchedule emi = emiScheduleRepository.findById(emiScheduleId)
                .orElseThrow(() -> new IllegalArgumentException("EMI not found."));
        LoanAccount loan = emi.getLoanAccount();
        BigDecimal total = emi.getEmiAmount().add(emi.getLateFee());
        NotificationType type = emi.getStatus() == EmiStatus.OVERDUE ? NotificationType.EMI_OVERDUE : NotificationType.EMI_DUE_SOON;
        String title = (type == NotificationType.EMI_OVERDUE ? "Overdue Reminder: " : "Payment Reminder: ")
                + loan.getLoanAccountNo() + " EMI #" + emi.getInstallmentNo();
        String msg = "Reminder from KrishiSetu Admin: Your EMI #" + emi.getInstallmentNo()
                + " (Due: " + emi.getDueDate() + ") has a payable amount of Rs. " + total
                + ". Please complete payment at your earliest convenience.";
        notificationService.notify(loan.getFarmer(), type, title, msg, "EMI_SCHEDULE", emi.getId(), isEmailEnabled());
    }

    private boolean isEnabled() {
        return settingRepository.findById("reminders.enabled")
                .map(s -> Boolean.parseBoolean(s.getSettingValue()))
                .orElse(appProperties.getReminders().isEnabled());
    }

    private boolean isEmailEnabled() {
        return settingRepository.findById("reminders.email_enabled")
                .map(s -> Boolean.parseBoolean(s.getSettingValue()))
                .orElse(appProperties.getMail().isEnabled());
    }

    private int getDaysBeforeDue() {
        return settingRepository.findById("reminders.days_before_due")
                .map(s -> {
                    try { return Math.max(0, Integer.parseInt(s.getSettingValue())); }
                    catch (Exception e) { return appProperties.getReminders().getDaysBeforeDue(); }
                })
                .orElse(appProperties.getReminders().getDaysBeforeDue());
    }

    private BigDecimal getLateFeePercentMonthly() {
        return settingRepository.findById("loans.late_fee_percent_monthly")
                .map(s -> {
                    try { return new BigDecimal(s.getSettingValue()); }
                    catch (Exception e) { return new BigDecimal("1.0"); }
                })
                .orElse(new BigDecimal("1.0"));
    }
}
