package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateRecordRequest;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Record;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RecordRepository;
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

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("RecordController Integration Tests")
class RecordControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private Model testModel;
    private UUID modelId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        userId = UUID.randomUUID();
        
        // Очистка данных
        recordRepository.deleteAll();
        attributeRepository.deleteAll();
        modelRepository.deleteAll();

        // Создание тестовой модели
        testModel = Model.builder()
                .name("Product")
                .description("Product model")
                .version(1)
                .build();
        testModel = modelRepository.save(testModel);
        modelId = testModel.getId();

        // Создание тестового атрибута
        Attribute nameAttribute = Attribute.builder()
                .model(testModel)
                .name("name")
                .type(Attribute.AttributeType.STRING)
                .required(true)
                .build();
        attributeRepository.save(nameAttribute);

        Attribute priceAttribute = Attribute.builder()
                .model(testModel)
                .name("price")
                .type(Attribute.AttributeType.FLOAT)
                .required(false)
                .build();
        attributeRepository.save(priceAttribute);
    }

    @Test
    @DisplayName("Должен создать запись с валидными данными")
    void testCreateRecord_Success() throws Exception {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of(
                        "name", "Test Product",
                        "price", 100.50
                ))
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/models/{modelId}/records", modelId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.modelId").value(modelId.toString()))
                .andExpect(jsonPath("$.data.name").value("Test Product"))
                .andExpect(jsonPath("$.data.price").value(100.50))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.status").value("active"));
    }

    @Test
    @DisplayName("Должен вернуть 404 если модель не найдена")
    void testCreateRecord_ModelNotFound() throws Exception {
        // Given
        UUID nonExistentModelId = UUID.randomUUID();
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("name", "Test Product"))
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/models/{modelId}/records", nonExistentModelId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Должен вернуть 400 если обязательное поле отсутствует")
    void testCreateRecord_RequiredFieldMissing() throws Exception {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("price", 100.50)) // name отсутствует
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/models/{modelId}/records", modelId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("Должен вернуть 400 если тип данных неверный")
    void testCreateRecord_InvalidType() throws Exception {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of(
                        "name", 123, // Неверный тип (число вместо строки)
                        "price", 100.50
                ))
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/models/{modelId}/records", modelId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("Должен получить запись по ID")
    void testGetRecordById_Success() throws Exception {
        // Given
        Record record = Record.builder()
                .model(testModel)
                .data("{\"name\":\"Test Product\",\"price\":100.50}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();
        record = recordRepository.save(record);
        UUID recordId = record.getId();

        // When & Then
        mockMvc.perform(get("/api/v1/models/{modelId}/records/{id}", modelId, recordId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recordId.toString()))
                .andExpect(jsonPath("$.modelId").value(modelId.toString()))
                .andExpect(jsonPath("$.data.name").value("Test Product"))
                .andExpect(jsonPath("$.data.price").value(100.50));
    }

    @Test
    @DisplayName("Должен вернуть 404 если запись не найдена")
    void testGetRecordById_NotFound() throws Exception {
        // Given
        UUID nonExistentRecordId = UUID.randomUUID();

        // When & Then
        mockMvc.perform(get("/api/v1/models/{modelId}/records/{id}", modelId, nonExistentRecordId))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Должен получить список записей модели")
    void testGetRecordsByModelId_Success() throws Exception {
        // Given
        Record record1 = Record.builder()
                .model(testModel)
                .data("{\"name\":\"Product 1\",\"price\":100.0}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();
        recordRepository.save(record1);

        Record record2 = Record.builder()
                .model(testModel)
                .data("{\"name\":\"Product 2\",\"price\":200.0}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();
        recordRepository.save(record2);

        // When & Then
        mockMvc.perform(get("/api/v1/models/{modelId}/records", modelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[1].id").exists());
    }

    @Test
    @DisplayName("Должен создать запись без X-User-Id заголовка (генерирует UUID)")
    void testCreateRecord_WithoutUserIdHeader() throws Exception {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("name", "Test Product"))
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/models/{modelId}/records", modelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.createdBy").exists());
    }

    @Test
    @DisplayName("Должен создать запись с пустым списком записей")
    void testGetRecordsByModelId_EmptyList() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/models/{modelId}/records", modelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
