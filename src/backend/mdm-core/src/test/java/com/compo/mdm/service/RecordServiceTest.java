package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRecordRequest;
import com.compo.mdm.dto.RecordResponse;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Record;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecordServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private ModelRepository modelRepository;

    @Mock
    private AttributeRepository attributeRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private RecordService recordService;

    private Model testModel;
    private UUID modelId;
    private UUID userId;
    private Attribute testAttribute;

    @BeforeEach
    void setUp() {
        modelId = UUID.randomUUID();
        userId = UUID.randomUUID();
        
        testModel = Model.builder()
                .id(modelId)
                .name("Product")
                .description("Product model")
                .version(1)
                .build();

        testAttribute = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("name")
                .type(Attribute.AttributeType.STRING)
                .required(true)
                .build();
    }

    @Test
    void testCreateRecord_Success() throws Exception {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("name", "Test Product"))
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(testAttribute));
        when(recordRepository.findByModelId(modelId)).thenReturn(Collections.emptyList());
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"name\":\"Test Product\"}");

        Record savedRecord = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"name\":\"Test Product\"}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.save(any(Record.class))).thenReturn(savedRecord);
        when(objectMapper.readTree(anyString())).thenReturn(new ObjectMapper().readTree("{\"name\":\"Test Product\"}"));

        // When
        RecordResponse response = recordService.createRecord(modelId, request, userId);

        // Then
        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals(modelId, response.getModelId());
        verify(recordRepository, times(1)).save(any(Record.class));
    }

    @Test
    void testCreateRecord_ModelNotFound() {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("name", "Test Product"))
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, 
                () -> recordService.createRecord(modelId, request, userId));
        verify(recordRepository, never()).save(any(Record.class));
    }

    @Test
    void testCreateRecord_RequiredFieldMissing() {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Collections.emptyMap()) // Пустые данные
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(testAttribute));

        // When & Then
        ValidationException exception = assertThrows(ValidationException.class,
                () -> recordService.createRecord(modelId, request, userId));
        assertTrue(exception.getMessage().contains("обязательно"));
        verify(recordRepository, never()).save(any(Record.class));
    }

    @Test
    void testCreateRecord_InvalidType() {
        // Given
        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("name", 123)) // Неверный тип (число вместо строки)
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(testAttribute));

        // When & Then
        ValidationException exception = assertThrows(ValidationException.class,
                () -> recordService.createRecord(modelId, request, userId));
        assertTrue(exception.getMessage().contains("строка"));
        verify(recordRepository, never()).save(any(Record.class));
    }

    @Test
    void testCreateRecord_IntegerType_Success() throws Exception {
        // Given
        Attribute priceAttribute = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("price")
                .type(Attribute.AttributeType.INTEGER)
                .required(true)
                .build();

        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("price", 100))
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(priceAttribute));
        when(recordRepository.findByModelId(modelId)).thenReturn(Collections.emptyList());
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"price\":100}");

        Record savedRecord = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"price\":100}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.save(any(Record.class))).thenReturn(savedRecord);
        when(objectMapper.readTree(anyString())).thenReturn(new ObjectMapper().readTree("{\"price\":100}"));

        // When
        RecordResponse response = recordService.createRecord(modelId, request, userId);

        // Then
        assertNotNull(response);
        verify(recordRepository, times(1)).save(any(Record.class));
    }

    @Test
    void testCreateRecord_FloatType_Success() throws Exception {
        // Given
        Attribute weightAttribute = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("weight")
                .type(Attribute.AttributeType.FLOAT)
                .required(false)
                .build();

        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("weight", 1.5))
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(weightAttribute));
        when(recordRepository.findByModelId(modelId)).thenReturn(Collections.emptyList());
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"weight\":1.5}");

        Record savedRecord = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"weight\":1.5}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.save(any(Record.class))).thenReturn(savedRecord);
        when(objectMapper.readTree(anyString())).thenReturn(new ObjectMapper().readTree("{\"weight\":1.5}"));

        // When
        RecordResponse response = recordService.createRecord(modelId, request, userId);

        // Then
        assertNotNull(response);
        verify(recordRepository, times(1)).save(any(Record.class));
    }

    @Test
    void testCreateRecord_BooleanType_Success() throws Exception {
        // Given
        Attribute activeAttribute = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("active")
                .type(Attribute.AttributeType.BOOLEAN)
                .required(false)
                .build();

        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("active", true))
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(activeAttribute));
        when(recordRepository.findByModelId(modelId)).thenReturn(Collections.emptyList());
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"active\":true}");

        Record savedRecord = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"active\":true}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.save(any(Record.class))).thenReturn(savedRecord);
        when(objectMapper.readTree(anyString())).thenReturn(new ObjectMapper().readTree("{\"active\":true}"));

        // When
        RecordResponse response = recordService.createRecord(modelId, request, userId);

        // Then
        assertNotNull(response);
        verify(recordRepository, times(1)).save(any(Record.class));
    }

    @Test
    void testCreateRecord_EnumType_Success() throws Exception {
        // Given
        String enumValuesJson = "[\"active\",\"inactive\",\"pending\"]";
        Attribute statusAttribute = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("status")
                .type(Attribute.AttributeType.ENUM)
                .enumValues(enumValuesJson)
                .required(true)
                .build();

        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("status", "active"))
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(statusAttribute));
        when(recordRepository.findByModelId(modelId)).thenReturn(Collections.emptyList());
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"status\":\"active\"}");
        when(objectMapper.readValue(eq(enumValuesJson), eq(String[].class)))
                .thenReturn(new String[]{"active", "inactive", "pending"});

        Record savedRecord = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"status\":\"active\"}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.save(any(Record.class))).thenReturn(savedRecord);
        when(objectMapper.readTree(anyString())).thenReturn(new ObjectMapper().readTree("{\"status\":\"active\"}"));

        // When
        RecordResponse response = recordService.createRecord(modelId, request, userId);

        // Then
        assertNotNull(response);
        verify(recordRepository, times(1)).save(any(Record.class));
    }

    @Test
    void testCreateRecord_EnumType_InvalidValue() throws Exception {
        // Given
        String enumValuesJson = "[\"active\",\"inactive\",\"pending\"]";
        Attribute statusAttribute = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("status")
                .type(Attribute.AttributeType.ENUM)
                .enumValues(enumValuesJson)
                .required(true)
                .build();

        CreateRecordRequest request = CreateRecordRequest.builder()
                .data(Map.of("status", "unknown")) // Неверное значение
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(attributeRepository.findByModelId(modelId)).thenReturn(List.of(statusAttribute));
        when(objectMapper.readValue(eq(enumValuesJson), eq(String[].class)))
                .thenReturn(new String[]{"active", "inactive", "pending"});

        // When & Then
        ValidationException exception = assertThrows(ValidationException.class,
                () -> recordService.createRecord(modelId, request, userId));
        assertTrue(exception.getMessage().contains("не входит в список"));
        verify(recordRepository, never()).save(any(Record.class));
    }

    @Test
    void testGetRecordById_Success() throws Exception {
        // Given
        UUID recordId = UUID.randomUUID();
        Record record = Record.builder()
                .id(recordId)
                .model(testModel)
                .data("{\"name\":\"Test Product\"}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.findById(recordId)).thenReturn(Optional.of(record));
        when(objectMapper.readTree(anyString())).thenReturn(new ObjectMapper().readTree("{\"name\":\"Test Product\"}"));

        // When
        RecordResponse response = recordService.getRecordById(recordId);

        // Then
        assertNotNull(response);
        assertEquals(recordId, response.getId());
        assertEquals(modelId, response.getModelId());
    }

    @Test
    void testGetRecordById_NotFound() {
        // Given
        UUID recordId = UUID.randomUUID();
        when(recordRepository.findById(recordId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class,
                () -> recordService.getRecordById(recordId));
    }

    @Test
    void testGetRecordsByModelId_Success() throws Exception {
        // Given
        Record record1 = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"name\":\"Product 1\"}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        Record record2 = Record.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .data("{\"name\":\"Product 2\"}")
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        when(recordRepository.findActiveByModelId(modelId)).thenReturn(List.of(record1, record2));
        when(objectMapper.readTree(anyString()))
                .thenReturn(new ObjectMapper().readTree("{\"name\":\"Product 1\"}"))
                .thenReturn(new ObjectMapper().readTree("{\"name\":\"Product 2\"}"));

        // When
        List<RecordResponse> response = recordService.getRecordsByModelId(modelId);

        // Then
        assertNotNull(response);
        assertEquals(2, response.size());
    }
}
