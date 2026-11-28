package com.example.pay_scope.controllers;

import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.NotificationService;
import com.example.pay_scope.service.dto.Views.NotificationView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** UC-18 «Просматривать уведомления о платежах» (FR-27, FR-37). Только роль «Клиент». */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public Page<NotificationView> list(@AuthenticationPrincipal AuthUser actor,
                                       @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.list(actor, pageable);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal AuthUser actor) {
        return Map.of("count", notificationService.unreadCount(actor));
    }

    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        notificationService.markAsRead(actor, id);
    }
}