package com.compo.mdm.service;

import com.compo.mdm.dto.NotificationResponse;
import com.compo.mdm.entity.Notification;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.NotificationRepository;
import com.compo.mdm.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("NotificationService Unit Tests")
class NotificationServiceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private User testUser;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        userRepository.deleteAll();

        testUserId = UUID.randomUUID();

        testUser = User.builder()
                .id(testUserId)
                .username("testuser")
                .email("test@example.com")
                .password(passwordEncoder.encode("password"))
                .role(UserRole.USER)
                .enabled(true)
                .build();
        testUser = userRepository.save(testUser);

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                testUser.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    @DisplayName("Должен создать уведомление")
    void shouldCreateNotification() {
        // Given
        Notification.Type type = Notification.Type.WORKFLOW_APPROVAL_REQUIRED;
        String title = "Approval required";
        String message = "You need to approve changes";
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("workflowInstanceId", UUID.randomUUID().toString());

        // When
        NotificationResponse response = notificationService.createNotification(
                testUserId, type, title, message, metadata);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getUserId()).isEqualTo(testUserId);
        assertThat(response.getType()).isEqualTo(type);
        assertThat(response.getTitle()).isEqualTo(title);
        assertThat(response.getMessage()).isEqualTo(message);
        assertThat(response.getStatus()).isEqualTo(Notification.Status.UNREAD);
        assertThat(response.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Должен выбросить исключение для несуществующего пользователя")
    void shouldThrowExceptionForNonExistentUser() {
        // Given
        UUID nonExistentUserId = UUID.randomUUID();

        // When & Then
        assertThatThrownBy(() -> notificationService.createNotification(
                nonExistentUserId,
                Notification.Type.WORKFLOW_APPROVAL_REQUIRED,
                "Title",
                "Message",
                null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустом заголовке")
    void shouldThrowExceptionForEmptyTitle() {
        // When & Then
        assertThatThrownBy(() -> notificationService.createNotification(
                testUserId,
                Notification.Type.WORKFLOW_APPROVAL_REQUIRED,
                "",
                "Message",
                null))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Title is required");
    }

    @Test
    @DisplayName("Должен получить список уведомлений пользователя")
    void shouldGetNotifications() {
        // Given
        createTestNotification(testUserId, Notification.Status.UNREAD);
        createTestNotification(testUserId, Notification.Status.READ);
        createTestNotification(testUserId, Notification.Status.UNREAD);

        // When
        var response = notificationService.getNotifications(
                testUserId, null, null, 0, 20);

        // Then
        assertThat(response.getContent()).hasSize(3);
        assertThat(response.getPage().getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("Должен фильтровать уведомления по статусу")
    void shouldFilterNotificationsByStatus() {
        // Given
        createTestNotification(testUserId, Notification.Status.UNREAD);
        createTestNotification(testUserId, Notification.Status.READ);
        createTestNotification(testUserId, Notification.Status.UNREAD);

        // When
        var response = notificationService.getNotifications(
                testUserId, Notification.Status.UNREAD, null, 0, 20);

        // Then
        assertThat(response.getContent()).hasSize(2);
        assertThat(response.getContent()).allMatch(n -> n.getStatus() == Notification.Status.UNREAD);
    }

    @Test
    @DisplayName("Должен отметить уведомление как прочитанное")
    void shouldMarkAsRead() {
        // Given
        Notification notification = createTestNotification(testUserId, Notification.Status.UNREAD);

        // When
        NotificationResponse response = notificationService.markAsRead(notification.getId(), testUserId);

        // Then
        assertThat(response.getStatus()).isEqualTo(Notification.Status.READ);
        assertThat(response.getReadAt()).isNotNull();
    }

    @Test
    @DisplayName("Должен выбросить исключение при попытке отметить чужое уведомление")
    void shouldThrowExceptionForOtherUserNotification() {
        // Given
        User otherUser = User.builder()
                .id(UUID.randomUUID())
                .username("otheruser")
                .email("other@example.com")
                .password(passwordEncoder.encode("password"))
                .role(UserRole.USER)
                .enabled(true)
                .build();
        otherUser = userRepository.save(otherUser);

        Notification notification = createTestNotification(otherUser.getId(), Notification.Status.UNREAD);

        // When & Then
        assertThatThrownBy(() -> notificationService.markAsRead(notification.getId(), testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("don't have access");
    }

    @Test
    @DisplayName("Должен отметить все уведомления как прочитанные")
    void shouldMarkAllAsRead() {
        // Given
        createTestNotification(testUserId, Notification.Status.UNREAD);
        createTestNotification(testUserId, Notification.Status.UNREAD);
        createTestNotification(testUserId, Notification.Status.UNREAD);

        // When
        int updatedCount = notificationService.markAllAsRead(testUserId);

        // Then
        assertThat(updatedCount).isEqualTo(3);
        
        var notifications = notificationRepository.findByUserIdAndStatus(
                testUserId, Notification.Status.UNREAD, PageRequest.of(0, 20));
        assertThat(notifications.getContent()).isEmpty();
    }

    @Test
    @DisplayName("Должен получить количество непрочитанных уведомлений")
    void shouldGetUnreadCount() {
        // Given
        createTestNotification(testUserId, Notification.Status.UNREAD);
        createTestNotification(testUserId, Notification.Status.UNREAD);
        createTestNotification(testUserId, Notification.Status.READ);

        // When
        long count = notificationService.getUnreadCount(testUserId);

        // Then
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Должен удалить уведомление")
    void shouldDeleteNotification() {
        // Given
        Notification notification = createTestNotification(testUserId, Notification.Status.UNREAD);

        // When
        notificationService.deleteNotification(notification.getId(), testUserId);

        // Then
        assertThat(notificationRepository.findById(notification.getId())).isEmpty();
    }

    private Notification createTestNotification(UUID userId, Notification.Status status) {
        Notification notification = Notification.builder()
                .id(UUID.randomUUID())
                .user(userRepository.findById(userId).orElseThrow())
                .type(Notification.Type.WORKFLOW_APPROVAL_REQUIRED)
                .title("Test Notification")
                .message("Test message")
                .status(status)
                .build();
        return notificationRepository.save(notification);
    }
}
