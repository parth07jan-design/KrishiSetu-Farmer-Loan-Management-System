package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.NotificationDtos.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import com.krishisetu.backend.service.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<List<NotificationResponse>> list() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(notificationService.listForUser(user.id()));
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountResponse> unreadCount() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(new UnreadCountResponse(notificationService.unreadCount(user.id())));
    }

    @PatchMapping("/{notificationId}/read")
    public ApiResponse<Void> markRead(@PathVariable Long notificationId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        notificationService.markRead(notificationId, user.id());
        return ApiResponse.ok("Notification marked as read.", null);
    }

    @PatchMapping("/read-all")
    public ApiResponse<Void> markAllRead() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        notificationService.markAllRead(user.id());
        return ApiResponse.ok("All notifications marked as read.", null);
    }
}
