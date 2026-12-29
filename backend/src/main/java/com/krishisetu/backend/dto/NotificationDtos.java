package com.krishisetu.backend.dto;

import com.krishisetu.backend.entity.NotificationType;
import java.time.LocalDateTime;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationResponse(
            Long id,
            String title,
            String message,
            NotificationType type,
            String relatedEntityType,
            Long relatedEntityId,
            boolean read,
            boolean emailSent,
            String emailError,
            LocalDateTime createdAt
    ) {}

    public record UnreadCountResponse(long unreadCount) {}
}
