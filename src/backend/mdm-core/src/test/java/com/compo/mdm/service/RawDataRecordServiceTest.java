package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRawDataRecordRequest;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.RawDataRecord;
import com.compo.mdm.repository.DataSourceRepository;
import com.compo.mdm.repository.RawDataRecordRepository;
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
@DisplayName("RawDataRecordService Unit Tests")
class RawDataRecordServiceTest {

    @Autowired
    private RawDataRecordService rawDataRecordService;

    @Autowired
    private RawDataRecordRepository rawDataRecordRepository;

    @Autowired
    private DataSourceRepository dataSourceRepository;

    private DataSource testDataSource;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        rawDataRecordRepository.deleteAll();
        dataSourceRepository.deleteAll();

        testDataSource = DataSource.builder()
                .id(UUID.randomUUID())
                .name("Test Source")
                .sourceType(DataSource.SourceType.API)
                .status(DataSource.Status.ACTIVE)
                .createdBy(testUserId)
                .build();
        testDataSource = dataSourceRepository.save(testDataSource);
    }

    @Test
    @DisplayName("Должен создать raw data record")
    void shouldCreateRawDataRecord() {
        // Given
        CreateRawDataRecordRequest request = new CreateRawDataRecordRequest();
        request.setDataSourceId(testDataSource.getId());
        request.setRawData(Map.of("field1", "value1", "field2", "value2"));
        request.setMetadata(Map.of("source", "test"));

        // When
        var response = rawDataRecordService.createRawDataRecord(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getDataSourceId()).isEqualTo(testDataSource.getId());
        assertThat(response.getStatus()).isEqualTo(RawDataRecord.Status.PENDING);
    }

    @Test
    @DisplayName("Должен получить raw data record по ID")
    void shouldGetRawDataRecordById() {
        // Given
        CreateRawDataRecordRequest request = new CreateRawDataRecordRequest();
        request.setDataSourceId(testDataSource.getId());
        request.setRawData(Map.of("field1", "value1"));
        var created = rawDataRecordService.createRawDataRecord(request, testUserId);

        // When
        var found = rawDataRecordService.getRawDataRecord(created.getId());

        // Then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(created.getId());
    }

    @Test
    @DisplayName("Должен обновить статус raw data record")
    void shouldUpdateRawDataRecordStatus() {
        // Given
        CreateRawDataRecordRequest request = new CreateRawDataRecordRequest();
        request.setDataSourceId(testDataSource.getId());
        request.setRawData(Map.of("field1", "value1"));
        var created = rawDataRecordService.createRawDataRecord(request, testUserId);
        assertThat(created.getStatus()).isEqualTo(RawDataRecord.Status.PENDING);

        // When
        rawDataRecordService.updateStatus(created.getId(), RawDataRecord.Status.PROCESSED, null, null, testUserId);

        // Then
        var updated = rawDataRecordService.getRawDataRecord(created.getId());
        assertThat(updated.getStatus()).isEqualTo(RawDataRecord.Status.PROCESSED);
    }
}
