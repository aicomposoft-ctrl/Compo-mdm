package com.compo.mdm.service;

import com.compo.mdm.dto.AuditLogResponse;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.repository.AuditLogRepository;
import com.compo.mdm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("AuditLogService Unit Tests")
class AuditLogServiceTest {

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;
    private UUID testModelId;
    private UUID testEntityId;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        userRepository.deleteAll();

        // Создаем тестового пользователя
        testUser = User.builder()
                .id(UUID.randomUUID())
                .username("testuser")
                .email("test@example.com")
                .password("encodedPassword")
                .role(UserRole.USER)
                .enabled(true)
                .build();
        testUser = userRepository.save(testUser);

        // Настраиваем SecurityContext
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                testUser.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        testModelId = UUID.randomUUID();
        testEntityId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Должен логировать действие CREATE")
    void shouldLogCreateAction() {
        // Given
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", "Test Model");

        // When
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.MODEL,
                testEntityId,
                "Test Model",
                testModelId,
                changes
        );

        // Then
        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs).hasSize(1);
        AuditLog log = logs.get(0);
        assertThat(log.getActionType()).isEqualTo(AuditLog.ActionType.CREATE);
        assertThat(log.getEntityType()).isEqualTo(AuditLog.EntityType.MODEL);
        assertThat(log.getEntityId()).isEqualTo(testEntityId);
        assertThat(log.getEntityName()).isEqualTo("Test Model");
        assertThat(log.getModelId()).isEqualTo(testModelId);
        assertThat(log.getUserId()).isEqualTo(testUser.getId());
        assertThat(log.getUsername()).isEqualTo("testuser");
        assertThat(log.getChanges()).isNotNull();
    }

    @Test
    @DisplayName("Должен логировать действие UPDATE")
    void shouldLogUpdateAction() {
        // Given
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", "Updated Model");
        changes.put("description", "Updated Description");

        // When
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.MODEL,
                testEntityId,
                "Updated Model",
                testModelId,
                changes
        );

        // Then
        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs).hasSize(1);
        AuditLog log = logs.get(0);
        assertThat(log.getActionType()).isEqualTo(AuditLog.ActionType.UPDATE);
        assertThat(log.getChanges()).contains("\"name\":\"Updated Model\"");
    }

    @Test
    @DisplayName("Должен логировать действие DELETE")
    void shouldLogDeleteAction() {
        // When
        auditLogService.logAction(
                AuditLog.ActionType.DELETE,
                AuditLog.EntityType.RECORD,
                testEntityId,
                "Test Record",
                testModelId,
                null
        );

        // Then
        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs).hasSize(1);
        AuditLog log = logs.get(0);
        assertThat(log.getActionType()).isEqualTo(AuditLog.ActionType.DELETE);
        assertThat(log.getEntityType()).isEqualTo(AuditLog.EntityType.RECORD);
    }

    @Test
    @DisplayName("Должен логировать действие без изменений")
    void shouldLogActionWithoutChanges() {
        // When
        auditLogService.logAction(
                AuditLog.ActionType.VIEW,
                AuditLog.EntityType.RECORD,
                testEntityId,
                "Test Record",
                testModelId,
                null
        );

        // Then
        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs).hasSize(1);
        AuditLog log = logs.get(0);
        assertThat(log.getChanges()).isNull();
    }

    @Test
    @DisplayName("Должен получить логи с пагинацией")
    void shouldGetAuditLogsWithPagination() {
        // Given - создаем несколько логов
        for (int i = 0; i < 5; i++) {
            auditLogService.logAction(
                    AuditLog.ActionType.CREATE,
                    AuditLog.EntityType.RECORD,
                    UUID.randomUUID(),
                    "Record " + i,
                    testModelId,
                    null
            );
        }

        // When
        Page<AuditLogResponse> page = auditLogService.getAuditLogs(
                null, null, null, null, null, null, null,
                PageRequest.of(0, 2)
        );

        // Then
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
    }

    @Test
    @DisplayName("Должен фильтровать логи по типу сущности")
    void shouldFilterLogsByEntityType() {
        // Given
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.MODEL,
                testEntityId,
                "Test Model",
                testModelId,
                null
        );
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                UUID.randomUUID(),
                "Test Record",
                testModelId,
                null
        );

        // When
        Page<AuditLogResponse> page = auditLogService.getAuditLogs(
                AuditLog.EntityType.MODEL, null, null, null, null, null, null,
                PageRequest.of(0, 10)
        );

        // Then
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getEntityType()).isEqualTo(AuditLog.EntityType.MODEL);
    }

    @Test
    @DisplayName("Должен фильтровать логи по ID сущности")
    void shouldFilterLogsByEntityId() {
        // Given
        UUID entityId1 = UUID.randomUUID();
        UUID entityId2 = UUID.randomUUID();

        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                entityId1,
                "Record 1",
                testModelId,
                null
        );
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                entityId2,
                "Record 2",
                testModelId,
                null
        );

        // When
        Page<AuditLogResponse> page = auditLogService.getAuditLogs(
                null, entityId1, null, null, null, null, null,
                PageRequest.of(0, 10)
        );

        // Then
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getEntityId()).isEqualTo(entityId1);
    }

    @Test
    @DisplayName("Должен фильтровать логи по пользователю")
    void shouldFilterLogsByUser() {
        // Given
        User anotherUser = User.builder()
                .id(UUID.randomUUID())
                .username("anotheruser")
                .email("another@example.com")
                .password("encodedPassword")
                .role(UserRole.USER)
                .enabled(true)
                .build();
        anotherUser = userRepository.save(anotherUser);

        // Логируем от текущего пользователя
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                testEntityId,
                "Record 1",
                testModelId,
                null
        );

        // Меняем пользователя в SecurityContext
        Authentication auth = new UsernamePasswordAuthenticationToken(
                anotherUser.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        // Логируем от другого пользователя
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                UUID.randomUUID(),
                "Record 2",
                testModelId,
                null
        );

        // When - фильтруем по первому пользователю
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        testUser.getUsername(),
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
                )
        );

        Page<AuditLogResponse> page = auditLogService.getAuditLogs(
                null, null, testUser.getId(), null, null, null, null,
                PageRequest.of(0, 10)
        );

        // Then
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getUserId()).isEqualTo(testUser.getId());
    }

    @Test
    @DisplayName("Должен получить историю сущности")
    void shouldGetEntityHistory() {
        // Given
        UUID entityId = UUID.randomUUID();
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                entityId,
                "Test Record",
                testModelId,
                null
        );
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.RECORD,
                entityId,
                "Test Record",
                testModelId,
                Map.of("name", "Updated")
        );
        auditLogService.logAction(
                AuditLog.ActionType.DELETE,
                AuditLog.EntityType.RECORD,
                entityId,
                "Test Record",
                testModelId,
                null
        );

        // When
        List<AuditLogResponse> history = auditLogService.getEntityHistory(
                AuditLog.EntityType.RECORD,
                entityId
        );

        // Then
        assertThat(history).hasSize(3);
        assertThat(history.get(0).getActionType()).isEqualTo(AuditLog.ActionType.CREATE);
        assertThat(history.get(1).getActionType()).isEqualTo(AuditLog.ActionType.UPDATE);
        assertThat(history.get(2).getActionType()).isEqualTo(AuditLog.ActionType.DELETE);
    }

    @Test
    @DisplayName("Должен корректно преобразовывать AuditLog в AuditLogResponse")
    void shouldConvertToResponse() {
        // Given
        Map<String, Object> changes = new HashMap<>();
        changes.put("field1", "value1");
        changes.put("field2", 123);

        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.MODEL,
                testEntityId,
                "Test Model",
                testModelId,
                changes
        );

        // When
        Page<AuditLogResponse> page = auditLogService.getAuditLogs(
                null, null, null, null, null, null, null,
                PageRequest.of(0, 10)
        );

        // Then
        assertThat(page.getContent()).hasSize(1);
        AuditLogResponse response = page.getContent().get(0);
        assertThat(response.getId()).isNotNull();
        assertThat(response.getUserId()).isEqualTo(testUser.getId());
        assertThat(response.getUsername()).isEqualTo("testuser");
        assertThat(response.getActionType()).isEqualTo(AuditLog.ActionType.UPDATE);
        assertThat(response.getEntityType()).isEqualTo(AuditLog.EntityType.MODEL);
        assertThat(response.getEntityId()).isEqualTo(testEntityId);
        assertThat(response.getChanges()).isNotNull();
        assertThat(response.getChanges().get("field1")).isEqualTo("value1");
        assertThat(response.getChanges().get("field2")).isEqualTo(123);
    }
}
