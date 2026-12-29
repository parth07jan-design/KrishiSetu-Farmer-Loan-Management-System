package com.krishisetu.backend.service;

import com.krishisetu.backend.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppProperties appProperties;
    private final String smtpUsername;
    private final String smtpPassword;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        AppProperties appProperties,
                        @Value("${spring.mail.username:}") String smtpUsername,
                        @Value("${spring.mail.password:}") String smtpPassword) {
        this.mailSenderProvider = mailSenderProvider;
        this.appProperties = appProperties;
        this.smtpUsername = smtpUsername;
        this.smtpPassword = smtpPassword;
    }

    public boolean isConfigured() {
        return appProperties.getMail().isEnabled()
                && smtpUsername != null && !smtpUsername.isBlank()
                && smtpPassword != null && !smtpPassword.isBlank()
                && !smtpPassword.contains("YOUR_")
                && mailSenderProvider.getIfAvailable() != null;
    }

    public record EmailResult(boolean sent, String error) {}

    public EmailResult sendPlainText(String to, String subject, String body) {
        if (!isConfigured()) {
            return new EmailResult(false, "SMTP not configured (set spring.mail.username & spring.mail.password)");
        }
        try {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender == null) {
                return new EmailResult(false, "Mail sender unavailable");
            }
            SimpleMailMessage msg = new SimpleMailMessage();
            String from = appProperties.getMail().getFrom();
            msg.setFrom((from == null || from.isBlank()) ? smtpUsername : from);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            sender.send(msg);
            return new EmailResult(true, null);
        } catch (Exception e) {
            log.warn("Failed to send email to {}: {}", to, e.getMessage());
            String err = e.getMessage();
            if (err != null && err.length() > 280) {
                err = err.substring(0, 280);
            }
            return new EmailResult(false, err != null ? err : "Email send error");
        }
    }
}
