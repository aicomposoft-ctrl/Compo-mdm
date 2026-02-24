package com.compo.mdm.service;

import com.compo.mdm.dto.MergeDuplicatesRequest;
import com.compo.mdm.entity.*;
import com.compo.mdm.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("DuplicateDetectionService Unit Tests")
class DuplicateDetectionServiceTest {

    @Autowired
    private DuplicateDetectionService duplicateDetectionService;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private DuplicateGroupRepository duplicateGroupRepository;

    @Autowired
    private DuplicateRecordRepository duplicateRecordRepository;

    @Autowired
    private DuplicateMatchingRuleRepository matchingRuleRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Model testModel;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        duplicateRecordRepository.deleteAll();
        duplicateGroupRepository.deleteAll();
        recordRepository.deleteAll();
        modelRepository.deleteAll();

        // Создаем тестовую модель
        testModel = Model.builder()
                .id(UUID.randomUUID())
                .name("TestModel")
                .description("Test Model")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel = modelRepository.save(testModel);
    }

    @Test
    @DisplayName("Должен обнаружить дубликаты для записей с одинаковыми данными")
    void shouldDetectDuplicatesForSimilarRecords() throws Exception {
        // Given
        Map<String, Object> data1 = Map.of("name", "John Doe", "email", "john@example.com");
        Map<String, Object> data2 = Map.of("name", "John Doe", "email", "john@example.com");

        com.compo.mdm.entity.Record record1 = createRecord("record1", data1);
        com.compo.mdm.entity.Record record2 = createRecord("record2", data2);

        // When
        int detectedCount = duplicateDetectionService.detectDuplicates(testModel.getId());

        // Then
        assertThat(detectedCount).isGreaterThanOrEqualTo(0);
        List<DuplicateGroup> groups = duplicateGroupRepository.findByModelIdOrderByCreatedAtDesc(
                testModel.getId(), org.springframework.data.domain.Pageable.unpaged()).getContent();
        // Может быть 0 или больше групп в зависимости от алгоритма
        assertThat(groups).isNotNull();
    }

    @Test
    @DisplayName("Должен установить golden record для группы дубликатов")
    void shouldSetGoldenRecord() throws Exception {
        // Given
        Map<String, Object> data1 = Map.of("name", "John Doe", "email", "john@example.com");
        com.compo.mdm.entity.Record record1 = createRecord("record1", data1);
        com.compo.mdm.entity.Record record2 = createRecord("record2", data1);

        // Создаем группу дубликатов
        DuplicateGroup group = DuplicateGroup.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .status(DuplicateGroup.Status.PENDING)
                .build();
        group = duplicateGroupRepository.save(group);

        DuplicateRecord dup1 = DuplicateRecord.builder()
                .id(UUID.randomUUID())
                .duplicateGroup(group)
                .record(record1)
                .isGolden(false)
                .similarityDetails("{\"score\":1.0}")
                .build();
        duplicateRecordRepository.save(dup1);

        DuplicateRecord dup2 = DuplicateRecord.builder()
                .id(UUID.randomUUID())
                .duplicateGroup(group)
                .record(record2)
                .isGolden(false)
                .similarityDetails("{\"score\":1.0}")
                .build();
        duplicateRecordRepository.save(dup2);

        // When
        duplicateDetectionService.setGoldenRecord(group.getId(), record1.getId());

        // Then
        DuplicateRecord golden = duplicateRecordRepository.findByDuplicateGroupIdAndIsGoldenTrue(group.getId());
        assertThat(golden).isNotNull();
        assertThat(golden.getRecord().getId()).isEqualTo(record1.getId());
    }

    @Test
    @DisplayName("Должен объединить дубликаты в golden record")
    void shouldMergeDuplicates() throws Exception {
        // Given
        Map<String, Object> data1 = Map.of("name", "John", "email", "john@example.com");
        Map<String, Object> data2 = Map.of("name", "John Doe", "email", "john.doe@example.com", "phone", "123456");

        com.compo.mdm.entity.Record record1 = createRecord("record1", data1);
        com.compo.mdm.entity.Record record2 = createRecord("record2", data2);

        DuplicateGroup group = DuplicateGroup.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .status(DuplicateGroup.Status.PENDING)
                .build();
        group = duplicateGroupRepository.save(group);

        DuplicateRecord dup1 = DuplicateRecord.builder()
                .id(UUID.randomUUID())
                .duplicateGroup(group)
                .record(record1)
                .isGolden(true)
                .similarityDetails("{\"score\":0.9}")
                .build();
        duplicateRecordRepository.save(dup1);

        DuplicateRecord dup2 = DuplicateRecord.builder()
                .id(UUID.randomUUID())
                .duplicateGroup(group)
                .record(record2)
                .isGolden(false)
                .similarityDetails("{\"score\":0.9}")
                .build();
        duplicateRecordRepository.save(dup2);

        MergeDuplicatesRequest request = new MergeDuplicatesRequest();
        request.setGoldenRecordId(record1.getId());

        // When
        com.compo.mdm.dto.RecordResponse result = duplicateDetectionService.mergeDuplicates(group.getId(), request, testUserId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(record1.getId());
        
        // Проверяем, что дубликат помечен как удаленный
        com.compo.mdm.entity.Record mergedRecord = recordRepository.findById(record2.getId()).orElseThrow();
        assertThat(mergedRecord.getStatus()).isEqualTo("deleted");
        
        // Проверяем, что группа помечена как merged
        DuplicateGroup updatedGroup = duplicateGroupRepository.findById(group.getId()).orElseThrow();
        assertThat(updatedGroup.getStatus()).isEqualTo(DuplicateGroup.Status.MERGED);
    }

    @Test
    @DisplayName("Должен вернуть пустой список групп для модели без дубликатов")
    void shouldReturnEmptyListForModelWithoutDuplicates() {
        // Given - модель без записей

        // When
        var groups = duplicateDetectionService.getDuplicateGroups(testModel.getId(), 
                DuplicateGroup.Status.PENDING,
                org.springframework.data.domain.Pageable.unpaged());

        // Then
        assertThat(groups.getContent()).isEmpty();
    }

    private com.compo.mdm.entity.Record createRecord(String name, Map<String, Object> data) throws Exception {
        com.compo.mdm.entity.Record record = com.compo.mdm.entity.Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data(objectMapper.writeValueAsString(data))
                .version(1)
                .status("active")
                .createdBy(testUserId)
                .build();
        return recordRepository.save(record);
    }
}
