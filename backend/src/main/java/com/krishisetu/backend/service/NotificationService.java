package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.NotificationDtos.NotificationResponse;
import com.krishisetu.backend.entity.Notification;
import com.krishisetu.backend.entity.NotificationType;
import com.krishisetu.backend.entity.User;
import com.krishisetu.backend.exception.ApiException;
import com.krishisetu.backend.repository.NotificationRepository;
import com.krishisetu.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Transactional
    public Notification notify(User user, NotificationType type, String title, String message,
                               String entityType, Long entityId, boolean sendEmail) {
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRelatedEntityType(entityType);
        n.setRelatedEntityId(entityId);
        n.setRead(false);

        if (sendEmail && user.getEmail() != null && !user.getEmail().isBlank()) {
            EmailService.EmailResult res = emailService.sendPlainText(
                    user.getEmail(),
                    "[KrishiSetu] " + title,
                    "Namaste " + user.getFullName() + ",\n\n" + message
                            + "\n\nRegards,\nKrishiSetu Farmer Loan Management System"
            );
            n.setEmailSent(res.sent());
            n.setEmailError(res.error());
        }
        return notificationRepository.save(n);
    }

    @Transactional
    public boolean notifyOnceToday(User user, NotificationType type, String title, String message,
                                   String entityType, Long entityId, boolean sendEmail) {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        boolean exists = notificationRepository
                .existsByUserIdAndTypeAndRelatedEntityTypeAndRelatedEntityIdAndCreatedAtAfter(
                        user.getId(), type, entityType, entityId, startOfDay);
        if (exists) {
            return false;
        }
        notify(user, type, title, message, entityType, entityId, sendEmail);
        return true;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));
        if (!n.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update your own notifications.");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.saveAll(list);
    }

    @Transactional
    public void notifyAllAdmins(NotificationType type, String title, String message,
                                String entityType, Long entityId) {
        List<User> admins = userRepository.findByRoleOrderByCreatedAtDesc(com.krishisetu.backend.entity.Role.ADMIN);
        for (User admin : admins) {
            notify(admin, type, title, message, entityType, entityId, false);
        }
    }

    private NotificationResponse toDto(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getType(),
                n.getRelatedEntityType(),
                n.getRelatedEntityId(),
                n.isRead(),
                n.isEmailSent(),
                n.getEmailError(),
                n.getCreatedAt()
        );
    }
}
