package com.compo.mdm.service;

import com.compo.mdm.dto.CreateDataMappingRequest;
import com.compo.mdm.entity.DataMapping;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.Model;
import com.compo.mdm.repository.DataMappingRepository;
import com.compo.mdm.repository.DataSourceRepository;
import com.compo.mdm.repository.ModelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("DataMappingService Unit Tests")
class DataMappingServiceTest {

    @Autowired
    private DataMappingService dataMappingService;

    @Autowired
    private DataMappingRepository dataMappingRepository;

    @Autowired
    private DataSourceRepository dataSourceRepository;

    @Autowired
    private ModelRepository modelRepository;

    private DataSource testDataSource;
    private Model testModel;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        dataMappingRepository.deleteAll();
        dataSourceRepository.deleteAll();
        modelRepository.deleteAll();

        testDataSource = DataSource.builder()
                .id(UUID.randomUUID())
                .name("Test Source")
                .sourceType(DataSource.SourceType.API)
                .status(DataSource.Status.ACTIVE)
                .createdBy(testUserId)
                .build();
        testDataSource = dataSourceRepository.save(testDataSource);

        testModel = Model.builder()
                .id(UUID.randomUUID())
                .name("TestModel")
                .description("Test")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel = modelRepository.save(testModel);
    }

    @Test
    @DisplayName("Должен создать data mapping")
    void shouldCreateDataMapping() {
        // Given
        CreateDataMappingRequest request = new CreateDataMappingRequest();
        request.setDataSourceId(testDataSource.getId());
        request.setModelId(testModel.getId());
        request.setName("Test Mapping");
        request.setDescription("Test Description");
        request.setMappingRules(java.util.List.of(
                Map.of("sourceField", "field1", "targetField", "targetField1")));
        request.setIsActive(true);

        // When
        var response = dataMappingService.createDataMapping(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Mapping");
        assertThat(response.getDataSourceId()).isEqualTo(testDataSource.getId());
        assertThat(response.getModelId()).isEqualTo(testModel.getId());
    }

    @Test
    @DisplayName("Должен создать data mapping с правильными параметрами")
    void shouldCreateDataMappingWithCorrectParams() {
        // Given
        CreateDataMappingRequest request = new CreateDataMappingRequest();
        request.setDataSourceId(testDataSource.getId());
        request.setModelId(testModel.getId());
        request.setName("Test Mapping 2");
        request.setDescription("Test Description 2");
        request.setMappingRules(java.util.List.of(
                Map.of("sourceField", "field1", "targetAttribute", "targetField1")));
        request.setIsActive(true);

        // When
        var response = dataMappingService.createDataMapping(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Mapping 2");
    }
}
