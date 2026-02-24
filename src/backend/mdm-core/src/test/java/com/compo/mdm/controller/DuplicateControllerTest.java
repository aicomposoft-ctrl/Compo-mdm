package com.compo.mdm.controller;

import com.compo.mdm.dto.MergeDuplicatesRequest;
import com.compo.mdm.entity.*;
import com.compo.mdm.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("DuplicateController Integration Tests")
class DuplicateControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private DuplicateGroupRepository duplicateGroupRepository;

    @Autowired
    private DuplicateRecordRepository duplicateRecordRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private Model testModel;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        testUserId = UUID.randomUUID();
        
        duplicateRecordRepository.deleteAll();
        duplicateGroupRepository.deleteAll();
        recordRepository.deleteAll();
        modelRepository.deleteAll();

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
    @DisplayName("GET /api/v1/models/{modelId}/duplicates - должен вернуть список групп дубликатов")
    void shouldGetDuplicateGroups() throws Exception {
        // Given
        DuplicateGroup group = DuplicateGroup.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .status(DuplicateGroup.Status.PENDING)
                .build();
        group = duplicateGroupRepository.save(group);

        // When & Then
        mockMvc.perform(get("/api/v1/models/{modelId}/duplicates", testModel.getId())
                        .header("X-User-Id", testUserId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("PUT /api/v1/duplicates/{groupId}/golden - должен установить golden record")
    void shouldSetGoldenRecord() throws Exception {
        // Given
        com.compo.mdm.entity.Record record = createRecord("test", Map.of("name", "Test"));
        DuplicateGroup group = DuplicateGroup.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .status(DuplicateGroup.Status.PENDING)
                .build();
        group = duplicateGroupRepository.save(group);

        DuplicateRecord dup = DuplicateRecord.builder()
                .id(UUID.randomUUID())
                .duplicateGroup(group)
                .record(record)
                .isGolden(false)
                .similarityDetails("{\"score\":1.0}")
                .build();
        duplicateRecordRepository.save(dup);

        // When & Then
        mockMvc.perform(put("/api/v1/duplicates/{groupId}/golden", group.getId())
                        .param("recordId", record.getId().toString())
                        .header("X-User-Id", testUserId.toString()))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /api/v1/duplicates/merge - должен объединить дубликаты")
    void shouldMergeDuplicates() throws Exception {
        // Given
        com.compo.mdm.entity.Record record1 = createRecord("record1", Map.of("name", "John"));
        com.compo.mdm.entity.Record record2 = createRecord("record2", Map.of("name", "John Doe"));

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

        // When & Then
        mockMvc.perform(post("/api/v1/duplicates/{groupId}/merge", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", testUserId.toString())
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(record1.getId().toString()));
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
