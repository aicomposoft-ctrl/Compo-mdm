package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Notifications", description = "API для управления уведомлениями")
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @Operation(summary = "Создать уведомление (внутренний API)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NotificationResponse> createNotification(
            @Valid @RequestBody CreateNotificationRequest request) {
        log.debug("POST /api/v1/notifications - Creating notification");
        NotificationResponse response = notificationService.createNotification(
                request.getUserId(),
                request.getType(),
                request.getTitle(),
                request.getMessage(),
                request.getMetadata()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Получить список уведомлений текущего пользователя")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PagedResponse<NotificationResponse>> getNotifications(
            @RequestParam(required = false) com.compo.mdm.entity.Notification.Status status,
            @RequestParam(required = false) com.compo.mdm.entity.Notification.Type type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") @Max(100) int size) {
        log.debug("GET /api/v1/notifications - Getting notifications");
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        PagedResponse<NotificationResponse> response = notificationService.getNotifications(
                userId, status, type, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Получить количество непрочитанных уведомлений")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UnreadCountResponse> getUnreadCount() {
        log.debug("GET /api/v1/notifications/unread-count - Getting unread count");
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        long count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(UnreadCountResponse.builder().count(count).build());
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Отметить уведомление как прочитанное")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable UUID id) {
        log.debug("PATCH /api/v1/notifications/{}/read - Marking as read", id);
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        NotificationResponse response = notificationService.markAsRead(id, userId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/mark-all-read")
    @Operation(summary = "Отметить все уведомления как прочитанные")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MarkAllReadResponse> markAllAsRead() {
        log.debug("POST /api/v1/notifications/mark-all-read - Marking all as read");
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        int updatedCount = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(MarkAllReadResponse.builder().updatedCount(updatedCount).build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить уведомление")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteNotification(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/notifications/{} - Deleting notification", id);
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        notificationService.deleteNotification(id, userId);
        return ResponseEntity.noContent().build();
    }
}
