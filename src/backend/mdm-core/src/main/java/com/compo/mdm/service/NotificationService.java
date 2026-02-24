package com.compo.mdm.service;

import com.compo.mdm.dto.NotificationResponse;
import com.compo.mdm.dto.PagedResponse;
import com.compo.mdm.entity.Notification;
import com.compo.mdm.entity.User;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.NotificationRepository;
import com.compo.mdm.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public NotificationResponse createNotification(
            UUID userId,
            Notification.Type type,
            String title,
            String message,
            Map<String, Object> metadata) {
        log.debug("Creating notification for user: {}, type: {}", userId, type);
        
        // Валидация входных данных
        if (userId == null) {
            throw new ValidationException("User ID is required");
        }
        
        if (type == null) {
            throw new ValidationException("Type is required");
        }
        
        if (title == null || title.trim().isEmpty()) {
            throw new ValidationException("Title is required");
        }
        
        if (title.length() > 255) {
            throw new ValidationException("Title must not exceed 255 characters");
        }
        
        if (message == null || message.trim().isEmpty()) {
            throw new ValidationException("Message is required");
        }
        
        if (message.length() > 2000) {
            throw new ValidationException("Message must not exceed 2000 characters");
        }
        
        // Проверка существования пользователя
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        
        // Создание уведомления
        String metadataJson = null;
        if (metadata != null) {
            try {
                metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (Exception e) {
                log.warn("Failed to serialize metadata to JSON", e);
            }
        }
        
        Notification notification = Notification.builder()
                .id(UUID.randomUUID())
                .user(user)
                .type(type)
                .title(title.trim())
                .message(message.trim())
                .status(Notification.Status.UNREAD)
                .metadata(metadataJson)
                .build();
        
        notification = notificationRepository.save(notification);
        
        log.info("Notification created: {} for user: {}", notification.getId(), userId);
        
        return toResponse(notification);
    }

    public PagedResponse<NotificationResponse> getNotifications(
            UUID userId,
            Notification.Status status,
            Notification.Type type,
            int page,
            int size) {
        log.debug("Getting notifications for user: {}, status: {}, type: {}, page: {}, size: {}", 
                userId, status, type, page, size);
        
        // Нормализация параметров
        if (size > 100) {
            size = 100;
        }
        
        Pageable pageable = PageRequest.of(page, size);
        Page<Notification> notifications;
        
        if (status != null && type != null) {
            // Фильтр по статусу и типу - сначала по статусу, затем фильтруем по типу
            Page<Notification> statusFiltered = notificationRepository.findByUserIdAndStatus(
                    userId, status, pageable);
            // Фильтрация по типу
            List<Notification> filtered = statusFiltered.getContent().stream()
                    .filter(n -> n.getType() == type)
                    .collect(Collectors.toList());
            // Создаем новую страницу с отфильтрованными результатами
            notifications = new org.springframework.data.domain.PageImpl<>(
                    filtered, pageable, filtered.size());
        } else if (status != null) {
            notifications = notificationRepository.findByUserIdAndStatus(userId, status, pageable);
        } else if (type != null) {
            notifications = notificationRepository.findByUserIdAndType(userId, type, pageable);
        } else {
            notifications = notificationRepository.findByUserIdOrderByStatusAndCreatedAt(userId, pageable);
        }
        
        List<NotificationResponse> content = notifications.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        
        PagedResponse.PageInfo pageInfo = PagedResponse.PageInfo.builder()
                .number(notifications.getNumber())
                .size(notifications.getSize())
                .totalElements(notifications.getTotalElements())
                .totalPages(notifications.getTotalPages())
                .build();
        
        return PagedResponse.<NotificationResponse>builder()
                .content(content)
                .page(pageInfo)
                .build();
    }

    public NotificationResponse markAsRead(UUID notificationId, UUID userId) {
        log.debug("Marking notification {} as read for user: {}", notificationId, userId);
        
        if (notificationId == null) {
            throw new ValidationException("Notification ID is required");
        }
        
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        
        // Проверка прав доступа
        if (!notification.getUser().getId().equals(userId)) {
            throw new ValidationException("You don't have access to this notification");
        }
        
        // Проверка статуса
        if (notification.getStatus() == Notification.Status.READ) {
            return toResponse(notification);
        }
        
        // Обновление статуса
        notification.setStatus(Notification.Status.READ);
        notification.setReadAt(LocalDateTime.now());
        notification = notificationRepository.save(notification);
        
        return toResponse(notification);
    }

    public int markAllAsRead(UUID userId) {
        log.debug("Marking all notifications as read for user: {}", userId);
        
        LocalDateTime now = LocalDateTime.now();
        int updatedCount = notificationRepository.markAllAsRead(userId, now);
        
        log.info("Marked {} notifications as read for user: {}", updatedCount, userId);
        
        return updatedCount;
    }

    public void deleteNotification(UUID notificationId, UUID userId) {
        log.debug("Deleting notification {} for user: {}", notificationId, userId);
        
        if (notificationId == null) {
            throw new ValidationException("Notification ID is required");
        }
        
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        
        // Проверка прав доступа
        if (!notification.getUser().getId().equals(userId)) {
            throw new ValidationException("You don't have access to this notification");
        }
        
        notificationRepository.delete(notification);
        
        log.info("Notification {} deleted", notificationId);
    }

    public long getUnreadCount(UUID userId) {
        log.debug("Getting unread count for user: {}", userId);
        
        return notificationRepository.countUnreadByUserId(userId);
    }

    @Scheduled(cron = "0 0 2 * * ?") // Каждый день в 2:00
    public void cleanupOldNotifications() {
        log.info("Starting cleanup of old notifications");
        
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(90);
        List<Notification> oldNotifications = notificationRepository.findOldNotifications(cutoffDate);
        
        if (oldNotifications.isEmpty()) {
            log.info("No old notifications to clean up");
            return;
        }
        
        int deletedCount = oldNotifications.size();
        notificationRepository.deleteAll(oldNotifications);
        
        log.info("Cleaned up {} old notifications", deletedCount);
    }
    
    private NotificationResponse toResponse(Notification notification) {
        Map<String, Object> metadata = null;
        if (notification.getMetadata() != null) {
            try {
                metadata = objectMapper.readValue(notification.getMetadata(), Map.class);
            } catch (Exception e) {
                log.warn("Failed to parse metadata JSON", e);
                metadata = new HashMap<>();
            }
        }
        
        return NotificationResponse.builder()
                .id(notification.getId())
                .userId(notification.getUser().getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .status(notification.getStatus())
                .metadata(metadata)
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .build();
    }
}
