package com.compo.mdm.service;

import com.compo.mdm.dto.DashboardStatsResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("DashboardService Unit Tests")
class DashboardServiceTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private DataSourceRepository dataSourceRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private RawDataRecordRepository rawDataRecordRepository;

    @Autowired
    private DuplicateGroupRepository duplicateGroupRepository;

    @Autowired
    private RecordVersionRepository recordVersionRepository;

    @Autowired
    private TaxonomyRepository taxonomyRepository;

    @Autowired
    private TaxonomyCategoryRepository taxonomyCategoryRepository;

    @Autowired
    private UserRepository userRepository;

    private UUID testUserId;
    private Model testModel;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();

        // Очищаем данные
        recordVersionRepository.deleteAll();
        taxonomyCategoryRepository.deleteAll();
        taxonomyRepository.deleteAll();
        duplicateGroupRepository.deleteAll();
        rawDataRecordRepository.deleteAll();
        auditLogRepository.deleteAll();
        recordRepository.deleteAll();
        dataSourceRepository.deleteAll();
        modelRepository.deleteAll();
        userRepository.deleteAll();

        // Создаем тестовую модель
        testModel = Model.builder()
                .id(UUID.randomUUID())
                .name("Test Model")
                .description("Test Description")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel = modelRepository.save(testModel);
    }

    @Test
    @DisplayName("Должен вернуть статистику с нулевыми значениями для пустой системы")
    void shouldReturnEmptyStatsForEmptySystem() {
        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats).isNotNull();
        assertThat(stats.getTotalModels()).isEqualTo(1); // testModel создан в setUp
        assertThat(stats.getTotalRecords()).isEqualTo(0);
        assertThat(stats.getTotalDataSources()).isEqualTo(0);
        assertThat(stats.getTotalUsers()).isEqualTo(0);
        assertThat(stats.getRecentActivities()).isEmpty();
    }

    @Test
    @DisplayName("Должен подсчитать общее количество моделей")
    void shouldCountTotalModels() {
        // Given
        Model model2 = Model.builder()
                .id(UUID.randomUUID())
                .name("Model 2")
                .description("Description 2")
                .version(1)
                .createdBy(testUserId)
                .build();
        modelRepository.save(model2);

        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats.getTotalModels()).isEqualTo(2);
    }

    @Test
    @DisplayName("Должен подсчитать общее количество записей")
    void shouldCountTotalRecords() {
        // Given
        com.compo.mdm.entity.Record record1 = com.compo.mdm.entity.Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .status("active")
                .createdBy(testUserId)
                .build();
        recordRepository.save(record1);

        com.compo.mdm.entity.Record record2 = com.compo.mdm.entity.Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .status("active")
                .createdBy(testUserId)
                .build();
        recordRepository.save(record2);

        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats.getTotalRecords()).isEqualTo(2);
    }

    @Test
    @DisplayName("Должен подсчитать активные источники данных")
    void shouldCountActiveDataSources() {
        // Given
        DataSource source1 = DataSource.builder()
                .id(UUID.randomUUID())
                .name("Source 1")
                .sourceType(DataSource.SourceType.API)
                .status(DataSource.Status.ACTIVE)
                .build();
        dataSourceRepository.save(source1);

        DataSource source2 = DataSource.builder()
                .id(UUID.randomUUID())
                .name("Source 2")
                .sourceType(DataSource.SourceType.FILE)
                .status(DataSource.Status.INACTIVE)
                .build();
        dataSourceRepository.save(source2);

        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats.getTotalDataSources()).isEqualTo(2);
    }

    @Test
    @DisplayName("Должен подсчитать общее количество пользователей")
    void shouldCountTotalUsers() {
        // Given
        User user1 = User.builder()
                .id(UUID.randomUUID())
                .username("user1")
                .email("user1@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .enabled(true)
                .build();
        userRepository.save(user1);

        User user2 = User.builder()
                .id(UUID.randomUUID())
                .username("user2")
                .email("user2@example.com")
                .password("encoded")
                .role(UserRole.ADMIN)
                .enabled(true)
                .build();
        userRepository.save(user2);

        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats.getTotalUsers()).isEqualTo(2);
    }

    @Test
    @DisplayName("Должен вернуть последние активности")
    void shouldReturnRecentActivities() {
        // Given
        User testUser = User.builder()
                .id(testUserId)
                .username("testuser")
                .email("test@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .enabled(true)
                .build();
        userRepository.save(testUser);

        // Создаем несколько аудит-логов
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .userId(testUserId)
                .username("testuser")
                .actionType(AuditLog.ActionType.CREATE)
                .entityType(AuditLog.EntityType.MODEL)
                .entityId(testModel.getId())
                .entityName("Test Model")
                .modelId(testModel.getId())
                .build();
        auditLogRepository.save(log1);

        AuditLog log2 = AuditLog.builder()
                .id(UUID.randomUUID())
                .userId(testUserId)
                .username("testuser")
                .actionType(AuditLog.ActionType.UPDATE)
                .entityType(AuditLog.EntityType.RECORD)
                .entityId(UUID.randomUUID())
                .entityName("Test Record")
                .modelId(testModel.getId())
                .build();
        auditLogRepository.save(log2);

        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats.getRecentActivities()).isNotEmpty();
        assertThat(stats.getRecentActivities().size()).isGreaterThanOrEqualTo(2);
    }

    @Test
    @DisplayName("Должен вернуть статистику с правильными типами данных")
    void shouldReturnStatsWithCorrectDataTypes() {
        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats.getTotalModels()).isInstanceOf(Long.class);
        assertThat(stats.getTotalRecords()).isInstanceOf(Long.class);
        assertThat(stats.getTotalDataSources()).isInstanceOf(Long.class);
        assertThat(stats.getTotalUsers()).isInstanceOf(Long.class);
        assertThat(stats.getRecentActivities()).isNotNull();
    }

    @Test
    @DisplayName("Должен корректно обрабатывать отсутствие данных")
    void shouldHandleMissingDataGracefully() {
        // Given - все данные удалены в setUp, кроме testModel

        // When
        DashboardStatsResponse stats = dashboardService.getDashboardStats();

        // Then
        assertThat(stats).isNotNull();
        assertThat(stats.getTotalModels()).isEqualTo(1);
        assertThat(stats.getTotalRecords()).isEqualTo(0);
        assertThat(stats.getTotalDataSources()).isEqualTo(0);
        assertThat(stats.getTotalUsers()).isEqualTo(0);
    }
}
