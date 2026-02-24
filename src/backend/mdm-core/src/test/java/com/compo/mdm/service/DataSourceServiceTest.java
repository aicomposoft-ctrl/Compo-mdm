package com.compo.mdm.service;

import com.compo.mdm.dto.CreateDataSourceRequest;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.repository.DataSourceRepository;

import java.util.Map;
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
@DisplayName("DataSourceService Unit Tests")
class DataSourceServiceTest {

    @Autowired
    private DataSourceService dataSourceService;

    @Autowired
    private DataSourceRepository dataSourceRepository;

    private UUID testUserId;
    private UUID testTenantId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testTenantId = UUID.randomUUID();
        dataSourceRepository.deleteAll();
    }

    @Test
    @DisplayName("Должен создать источник данных")
    void shouldCreateDataSource() {
        // Given
        CreateDataSourceRequest request = new CreateDataSourceRequest();
        request.setName("Test Source");
        request.setDescription("Test Description");
        request.setSourceType(DataSource.SourceType.API);
        request.setConnectionConfig(Map.of());

        // When
        var response = dataSourceService.createDataSource(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Source");
        assertThat(response.getSourceType()).isEqualTo(DataSource.SourceType.API);
        assertThat(response.getStatus()).isEqualTo(DataSource.Status.INACTIVE);
    }

    @Test
    @DisplayName("Должен получить источник данных по ID")
    void shouldGetDataSourceById() {
        // Given
        CreateDataSourceRequest request = new CreateDataSourceRequest();
        request.setName("Test Source");
        request.setDescription("Test");
        request.setSourceType(DataSource.SourceType.API);
        request.setConnectionConfig(Map.of());
        var created = dataSourceService.createDataSource(request, testUserId);

        // When
        var found = dataSourceService.getDataSource(created.getId());

        // Then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getName()).isEqualTo("Test Source");
    }

    @Test
    @DisplayName("Должен обновить источник данных")
    void shouldUpdateDataSource() {
        // Given
        CreateDataSourceRequest createRequest = new CreateDataSourceRequest();
        createRequest.setName("Original Name");
        createRequest.setDescription("Original");
        createRequest.setSourceType(DataSource.SourceType.API);
        createRequest.setConnectionConfig(Map.of());
        var created = dataSourceService.createDataSource(createRequest, testUserId);

        var updateRequest = new com.compo.mdm.dto.UpdateDataSourceRequest();
        updateRequest.setName("Updated Name");
        updateRequest.setDescription("Updated");

        // When
        var updated = dataSourceService.updateDataSource(created.getId(), updateRequest, testUserId);

        // Then
        assertThat(updated).isNotNull();
        assertThat(updated.getName()).isEqualTo("Updated Name");
        assertThat(updated.getDescription()).isEqualTo("Updated");
    }

    @Test
    @DisplayName("Должен удалить источник данных")
    void shouldDeleteDataSource() {
        // Given
        CreateDataSourceRequest request = new CreateDataSourceRequest();
        request.setName("Test Source");
        request.setDescription("Test");
        request.setSourceType(DataSource.SourceType.API);
        request.setConnectionConfig(Map.of());
        var created = dataSourceService.createDataSource(request, testUserId);

        // When
        dataSourceService.deleteDataSource(created.getId(), testUserId);

        // Then
        assertThat(dataSourceRepository.findById(created.getId())).isEmpty();
    }
}
