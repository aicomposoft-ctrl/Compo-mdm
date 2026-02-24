package com.compo.mdm.service;

import com.compo.mdm.dto.CreateAttributeRequest;
import com.compo.mdm.dto.CreateModelRequest;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.Model;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("ModelService Unit Tests")
class ModelServiceTest {

    @Autowired
    private ModelService modelService;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        modelRepository.deleteAll();
        attributeRepository.deleteAll();
    }

    @Test
    @DisplayName("Должен создать модель без атрибутов")
    void shouldCreateModelWithoutAttributes() {
        // Given
        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .description("Product catalog")
                .attributes(new ArrayList<>())
                .build();

        // When
        var response = modelService.createModel(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Product");
        assertThat(response.getDescription()).isEqualTo("Product catalog");
        assertThat(response.getVersion()).isEqualTo(1);
        assertThat(response.getAttributes()).isEmpty();
        assertThat(response.getCreatedBy()).isEqualTo(testUserId);
    }

    @Test
    @DisplayName("Должен создать модель с атрибутами")
    void shouldCreateModelWithAttributes() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("name")
                .type(Attribute.AttributeType.STRING)
                .required(true)
                .build());
        attributes.add(CreateAttributeRequest.builder()
                .name("price")
                .type(Attribute.AttributeType.FLOAT)
                .required(false)
                .unit("RUB")
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .description("Product catalog")
                .attributes(attributes)
                .build();

        // When
        var response = modelService.createModel(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAttributes()).hasSize(2);
        assertThat(response.getAttributes().get(0).getName()).isEqualTo("name");
        assertThat(response.getAttributes().get(0).getType()).isEqualTo("STRING");
        assertThat(response.getAttributes().get(1).getName()).isEqualTo("price");
        assertThat(response.getAttributes().get(1).getType()).isEqualTo("FLOAT");
        assertThat(response.getAttributes().get(1).getUnit()).isEqualTo("RUB");
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустом названии")
    void shouldThrowExceptionWhenNameIsEmpty() {
        // Given
        CreateModelRequest request = CreateModelRequest.builder()
                .name("")
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Название модели обязательно");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дубликате названия")
    void shouldThrowExceptionWhenNameDuplicate() {
        // Given
        Model existingModel = Model.builder()
                .name("Product")
                .version(1)
                .build();
        modelRepository.save(existingModel);

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустом названии атрибута")
    void shouldThrowExceptionWhenAttributeNameIsEmpty() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("")
                .type(Attribute.AttributeType.STRING)
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Название атрибута");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дубликате названия атрибута")
    void shouldThrowExceptionWhenAttributeNameDuplicate() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("name")
                .type(Attribute.AttributeType.STRING)
                .build());
        attributes.add(CreateAttributeRequest.builder()
                .name("name")
                .type(Attribute.AttributeType.INTEGER)
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует в модели");
    }

    @Test
    @DisplayName("Должен выбросить исключение для REFERENCE без referenceModelId")
    void shouldThrowExceptionForReferenceWithoutModelId() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("category")
                .type(Attribute.AttributeType.REFERENCE)
                .referenceModelId(null)
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("referenceModelId");
    }

    @Test
    @DisplayName("Должен выбросить исключение для ENUM без enumValues")
    void shouldThrowExceptionForEnumWithoutValues() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("status")
                .type(Attribute.AttributeType.ENUM)
                .enumValues(null)
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("enumValues");
    }

    @Test
    @DisplayName("Должен выбросить исключение для COMPOSITE без compositeSchema")
    void shouldThrowExceptionForCompositeWithoutSchema() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("address")
                .type(Attribute.AttributeType.COMPOSITE)
                .compositeSchema(null)
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("compositeSchema");
    }

    @Test
    @DisplayName("Должен создать модель с валидным ENUM")
    void shouldCreateModelWithValidEnum() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("status")
                .type(Attribute.AttributeType.ENUM)
                .enumValues("[\"active\", \"inactive\", \"pending\"]")
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When
        var response = modelService.createModel(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAttributes()).hasSize(1);
        assertThat(response.getAttributes().get(0).getEnumValues())
                .isEqualTo("[\"active\", \"inactive\", \"pending\"]");
    }

    @Test
    @DisplayName("Должен создать модель с валидным COMPOSITE")
    void shouldCreateModelWithValidComposite() {
        // Given
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("address")
                .type(Attribute.AttributeType.COMPOSITE)
                .compositeSchema("{\"street\": \"string\", \"city\": \"string\", \"zip\": \"string\"}")
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When
        var response = modelService.createModel(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAttributes()).hasSize(1);
        assertThat(response.getAttributes().get(0).getCompositeSchema())
                .contains("street");
    }

    @Test
    @DisplayName("Должен создать модель с валидным REFERENCE")
    void shouldCreateModelWithValidReference() {
        // Given
        Model categoryModel = Model.builder()
                .name("Category")
                .version(1)
                .build();
        categoryModel = modelRepository.save(categoryModel);

        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("category")
                .type(Attribute.AttributeType.REFERENCE)
                .referenceModelId(categoryModel.getId())
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When
        var response = modelService.createModel(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAttributes()).hasSize(1);
        assertThat(response.getAttributes().get(0).getReferenceModelId())
                .isEqualTo(categoryModel.getId());
    }

    @Test
    @DisplayName("Должен выбросить исключение для REFERENCE с несуществующей моделью")
    void shouldThrowExceptionForReferenceWithNonExistentModel() {
        // Given
        UUID nonExistentModelId = UUID.randomUUID();

        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("category")
                .type(Attribute.AttributeType.REFERENCE)
                .referenceModelId(nonExistentModelId)
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .attributes(attributes)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelService.createModel(request, testUserId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("не найдена");
    }

    @Test
    @DisplayName("Должен получить модель по ID")
    void shouldGetModelById() {
        // Given
        Model model = Model.builder()
                .name("Product")
                .description("Product catalog")
                .version(1)
                .build();
        model = modelRepository.save(model);

        // When
        var response = modelService.getModelById(model.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(model.getId());
        assertThat(response.getName()).isEqualTo("Product");
        assertThat(response.getDescription()).isEqualTo("Product catalog");
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующем ID")
    void shouldThrowExceptionForNonExistentId() {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When & Then
        assertThatThrownBy(() -> modelService.getModelById(nonExistentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("не найдена");
    }

    @Test
    @DisplayName("Должен получить все модели")
    void shouldGetAllModels() {
        // Given
        Model model1 = Model.builder().name("Product").version(1).build();
        Model model2 = Model.builder().name("Customer").version(1).build();
        modelRepository.save(model1);
        modelRepository.save(model2);

        // When
        var models = modelService.getAllModels();

        // Then
        assertThat(models).hasSize(2);
        assertThat(models).extracting("name")
                .containsExactlyInAnyOrder("Product", "Customer");
    }
}
