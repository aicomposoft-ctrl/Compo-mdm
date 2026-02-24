package com.compo.mdm.service;

import com.compo.mdm.dto.AttributeTemplateResponse;
import com.compo.mdm.dto.CreateAttributeTemplateRequest;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.AttributeTemplate;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.AttributeTemplateRepository;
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
@DisplayName("AttributeTemplateService Unit Tests")
class AttributeTemplateServiceTest {

    @Mock
    private AttributeTemplateRepository templateRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AttributeTemplateService attributeTemplateService;

    private UUID testUserId;
    private AttributeTemplate testTemplate;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        
        testTemplate = AttributeTemplate.builder()
                .id(UUID.randomUUID())
                .name("Product Name")
                .dataType(Attribute.AttributeType.STRING)
                .description("Standard product name attribute")
                .validationRulesJson("{\"maxLength\":255}")
                .createdBy(testUserId)
                .usageCount(0)
                .build();
    }

    @Test
    @DisplayName("Должен создать шаблон атрибута")
    void shouldCreateAttributeTemplate() {
        // Given
        CreateAttributeTemplateRequest request = CreateAttributeTemplateRequest.builder()
                .name("Product Name")
                .dataType("STRING")
                .description("Standard product name attribute")
                .build();

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            
            when(templateRepository.findByNameAndCreatedBy("Product Name", testUserId))
                    .thenReturn(Optional.empty());
            when(templateRepository.save(any(AttributeTemplate.class))).thenReturn(testTemplate);

            // When
            AttributeTemplateResponse response = attributeTemplateService.createTemplate(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isNotNull();
            assertThat(response.getName()).isEqualTo("Product Name");
            assertThat(response.getDataType()).isEqualTo("STRING");
            verify(templateRepository).save(any(AttributeTemplate.class));
        }
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустом названии")
    void shouldThrowExceptionWhenNameIsEmpty() {
        // Given
        CreateAttributeTemplateRequest request = CreateAttributeTemplateRequest.builder()
                .name("")
                .dataType("STRING")
                .build();

        // When & Then
        assertThatThrownBy(() -> attributeTemplateService.createTemplate(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Name is required");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дубликате названия")
    void shouldThrowExceptionWhenNameAlreadyExists() {
        // Given
        CreateAttributeTemplateRequest request = CreateAttributeTemplateRequest.builder()
                .name("Product Name")
                .dataType("STRING")
                .build();

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            
            when(templateRepository.findByNameAndCreatedBy("Product Name", testUserId))
                    .thenReturn(Optional.of(testTemplate));

            // When & Then
            assertThatThrownBy(() -> attributeTemplateService.createTemplate(request))
                    .isInstanceOf(ValidationException.class)
                    .hasMessageContaining("Template with this name already exists");
        }
    }

    @Test
    @DisplayName("Должен получить шаблон по ID")
    void shouldGetTemplateById() {
        // Given
        UUID templateId = testTemplate.getId();
        when(templateRepository.findById(templateId)).thenReturn(Optional.of(testTemplate));

        // When
        AttributeTemplateResponse response = attributeTemplateService.getTemplateById(templateId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(templateId);
        assertThat(response.getName()).isEqualTo("Product Name");
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующем шаблоне")
    void shouldThrowExceptionWhenTemplateNotFound() {
        // Given
        UUID nonExistentId = UUID.randomUUID();
        when(templateRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> attributeTemplateService.getTemplateById(nonExistentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Template not found");
    }

    @Test
    @DisplayName("Должен получить все шаблоны пользователя")
    void shouldGetTemplatesByUser() {
        // Given
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            
            when(templateRepository.findByCreatedBy(testUserId))
                    .thenReturn(List.of(testTemplate));

            // When
            List<AttributeTemplateResponse> templates = attributeTemplateService.getTemplatesByUser();

            // Then
            assertThat(templates).isNotNull();
            assertThat(templates.size()).isEqualTo(1);
            assertThat(templates.get(0).getName()).isEqualTo("Product Name");
        }
    }

    @Test
    @DisplayName("Должен найти шаблоны по поисковому запросу")
    void shouldSearchTemplates() {
        // Given
        String searchQuery = "Product";
        when(templateRepository.searchByNameOrDescription(searchQuery))
                .thenReturn(List.of(testTemplate));

        // When
        List<AttributeTemplateResponse> templates = attributeTemplateService.searchTemplates(searchQuery);

        // Then
        assertThat(templates).isNotNull();
        assertThat(templates.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("Должен увеличить счетчик использования")
    void shouldIncrementUsageCount() {
        // Given
        UUID templateId = testTemplate.getId();
        when(templateRepository.findById(templateId)).thenReturn(Optional.of(testTemplate));
        when(templateRepository.save(any(AttributeTemplate.class))).thenReturn(testTemplate);

        // When
        attributeTemplateService.incrementUsage(templateId);

        // Then
        verify(templateRepository).save(argThat(template -> 
            template.getUsageCount() == 1
        ));
    }

    @Test
    @DisplayName("Должен удалить шаблон")
    void shouldDeleteTemplate() {
        // Given
        UUID templateId = testTemplate.getId();
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            
            when(templateRepository.findById(templateId)).thenReturn(Optional.of(testTemplate));

            // When
            attributeTemplateService.deleteTemplate(templateId);

            // Then
            verify(templateRepository).delete(testTemplate);
        }
    }
}
