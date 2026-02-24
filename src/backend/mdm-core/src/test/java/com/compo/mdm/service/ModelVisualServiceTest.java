package com.compo.mdm.service;

import com.compo.mdm.dto.SaveLayoutRequest;
import com.compo.mdm.dto.ValidateModelRequest;
import com.compo.mdm.dto.ValidationResult;
import com.compo.mdm.dto.VisualModelStructureResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ModelVisualService Unit Tests")
class ModelVisualServiceTest {

    @Mock
    private ModelRepository modelRepository;

    @Mock
    private ModelLayoutRepository modelLayoutRepository;

    @Mock
    private RelationshipService relationshipService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private ModelVisualService modelVisualService;

    private UUID testUserId;
    private Model testModel;
    private Attribute testAttribute1;
    private Attribute testAttribute2;
    private ModelLayout testLayout;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();

        testModel = Model.builder()
                .id(UUID.randomUUID())
                .name("Product")
                .description("Product model")
                .version(1)
                .createdBy(testUserId)
                .build();

        testAttribute1 = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("name")
                .type(Attribute.AttributeType.STRING)
                .required(true)
                .uniqueConstraint(false)
                .build();

        testAttribute2 = Attribute.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .name("price")
                .type(Attribute.AttributeType.FLOAT)
                .required(false)
                .uniqueConstraint(false)
                .unit("USD")
                .build();

        testModel.setAttributes(List.of(testAttribute1, testAttribute2));

        testLayout = ModelLayout.builder()
                .id(UUID.randomUUID())
                .model(testModel)
                .modelPositionX(960.0f)
                .modelPositionY(540.0f)
                .attributePositionsJson("{\"attr-id-1\":{\"x\":100,\"y\":100}}")
                .createdBy(testUserId)
                .build();
    }

    @Test
    @DisplayName("Должен получить структуру модели для визуализации")
    void shouldGetVisualStructure() {
        // Given
        UUID modelId = testModel.getId();
        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(modelLayoutRepository.findByModelId(modelId)).thenReturn(Optional.of(testLayout));

        // When
        VisualModelStructureResponse response = modelVisualService.getVisualStructure(modelId, false);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getModel()).isNotNull();
        assertThat(response.getModel().getId()).isEqualTo(modelId);
        assertThat(response.getModel().getName()).isEqualTo("Product");
        assertThat(response.getModel().getAttributes()).isNotNull();
        assertThat(response.getModel().getAttributes().size()).isEqualTo(2);
        assertThat(response.getLayout()).isNotNull();
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующей модели")
    void shouldThrowExceptionWhenModelNotFound() {
        // Given
        UUID nonExistentId = UUID.randomUUID();
        when(modelRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> modelVisualService.getVisualStructure(nonExistentId, false))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Model not found");
    }

    @Test
    @DisplayName("Должен сохранить layout модели")
    void shouldSaveLayout() {
        // Given
        UUID modelId = testModel.getId();
        SaveLayoutRequest request = SaveLayoutRequest.builder()
                .modelPosition(SaveLayoutRequest.Position.builder()
                        .x(1000.0f)
                        .y(600.0f)
                        .build())
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(modelLayoutRepository.findByModelId(modelId)).thenReturn(Optional.empty());
        when(modelLayoutRepository.save(any(ModelLayout.class))).thenReturn(testLayout);

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);

            // When
            modelVisualService.saveLayout(modelId, request);

            // Then
            verify(modelLayoutRepository).save(any(ModelLayout.class));
        }
    }

    @Test
    @DisplayName("Должен обновить существующий layout")
    void shouldUpdateExistingLayout() {
        // Given
        UUID modelId = testModel.getId();
        SaveLayoutRequest request = SaveLayoutRequest.builder()
                .modelPosition(SaveLayoutRequest.Position.builder()
                        .x(1000.0f)
                        .y(600.0f)
                        .build())
                .build();

        when(modelRepository.findById(modelId)).thenReturn(Optional.of(testModel));
        when(modelLayoutRepository.findByModelId(modelId)).thenReturn(Optional.of(testLayout));
        when(modelLayoutRepository.save(any(ModelLayout.class))).thenReturn(testLayout);

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);

            // When
            modelVisualService.saveLayout(modelId, request);

            // Then
            verify(modelLayoutRepository).save(testLayout);
        }
    }

    @Test
    @DisplayName("Должен валидировать структуру модели - успешно")
    void shouldValidateModelStructureSuccessfully() {
        // Given
        ValidateModelRequest request = ValidateModelRequest.builder()
                .name("Product")
                .description("Product model")
                .attributes(List.of(
                        ValidateModelRequest.ValidateAttributeRequest.builder()
                                .name("name")
                                .dataType("STRING")
                                .required(true)
                                .build()
                ))
                .build();

        // When
        ValidationResult result = modelVisualService.validateModelStructure(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getValid()).isTrue();
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("Должен валидировать структуру модели - ошибка: пустое название")
    void shouldValidateModelStructureWithEmptyName() {
        // Given
        ValidateModelRequest request = ValidateModelRequest.builder()
                .name("")
                .attributes(List.of())
                .build();

        // When
        ValidationResult result = modelVisualService.validateModelStructure(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getValid()).isFalse();
        assertThat(result.getErrors().size()).isGreaterThan(0);
        assertThat(result.getErrors().stream()
                .anyMatch(e -> e.getField().equals("name"))).isTrue();
    }

    @Test
    @DisplayName("Должен валидировать структуру модели - ошибка: нет атрибутов")
    void shouldValidateModelStructureWithNoAttributes() {
        // Given
        ValidateModelRequest request = ValidateModelRequest.builder()
                .name("Product")
                .attributes(List.of())
                .build();

        // When
        ValidationResult result = modelVisualService.validateModelStructure(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getValid()).isFalse();
        assertThat(result.getErrors().stream()
                .anyMatch(e -> e.getField().equals("attributes"))).isTrue();
    }

    @Test
    @DisplayName("Должен валидировать структуру модели - ошибка: дубликат названий атрибутов")
    void shouldValidateModelStructureWithDuplicateAttributeNames() {
        // Given
        ValidateModelRequest request = ValidateModelRequest.builder()
                .name("Product")
                .attributes(List.of(
                        ValidateModelRequest.ValidateAttributeRequest.builder()
                                .name("name")
                                .dataType("STRING")
                                .build(),
                        ValidateModelRequest.ValidateAttributeRequest.builder()
                                .name("name")
                                .dataType("INTEGER")
                                .build()
                ))
                .build();

        // When
        ValidationResult result = modelVisualService.validateModelStructure(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getValid()).isFalse();
        assertThat(result.getErrors().stream()
                .anyMatch(e -> e.getMessage().contains("уникальным") || e.getMessage().contains("unique"))).isTrue();
    }
}
