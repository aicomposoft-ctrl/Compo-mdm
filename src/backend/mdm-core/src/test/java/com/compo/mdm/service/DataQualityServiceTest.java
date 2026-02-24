package com.compo.mdm.service;

import com.compo.mdm.dto.CreateMetricRequest;
import com.compo.mdm.entity.DataQualityMetric;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.DataQualityMetricRepository;
import com.compo.mdm.repository.ModelRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("DataQualityService Unit Tests")
class DataQualityServiceTest {

    @Autowired
    private DataQualityService dataQualityService;

    @Autowired
    private DataQualityMetricRepository metricRepository;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private Model testModel;
    private UUID testModelId;

    @BeforeEach
    void setUp() {
        metricRepository.deleteAll();
        modelRepository.deleteAll();

        testModelId = UUID.randomUUID();

        testModel = Model.builder()
                .id(testModelId)
                .name("Test Model")
                .description("Test Description")
                .build();
        testModel = modelRepository.save(testModel);

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "testuser",
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    @DisplayName("Должен создать метрику качества данных")
    void shouldCreateMetric() {
        // Given
        CreateMetricRequest request = new CreateMetricRequest();
        request.setModelId(testModelId);
        request.setName("Completeness Check");
        request.setType(DataQualityMetric.Type.COMPLETENESS);
        request.setWeight(new BigDecimal("0.5"));
        
        Map<String, Object> config = new HashMap<>();
        config.put("requiredFields", java.util.List.of("name", "email", "phone"));
        request.setConfig(config);

        // When
        DataQualityMetric metric = dataQualityService.createMetric(request);

        // Then
        assertThat(metric).isNotNull();
        assertThat(metric.getId()).isNotNull();
        assertThat(metric.getModel().getId()).isEqualTo(testModelId);
        assertThat(metric.getName()).isEqualTo("Completeness Check");
        assertThat(metric.getType()).isEqualTo(DataQualityMetric.Type.COMPLETENESS);
        assertThat(metric.getWeight()).isEqualByComparingTo(new BigDecimal("0.5"));
        assertThat(metric.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("Должен выбросить исключение для несуществующей модели")
    void shouldThrowExceptionForNonExistentModel() {
        // Given
        CreateMetricRequest request = new CreateMetricRequest();
        request.setModelId(UUID.randomUUID());
        request.setName("Test Metric");
        request.setType(DataQualityMetric.Type.COMPLETENESS);
        request.setWeight(new BigDecimal("0.5"));
        request.setConfig(new HashMap<>());

        // When & Then
        assertThatThrownBy(() -> dataQualityService.createMetric(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Model not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение при превышении суммы весов")
    void shouldThrowExceptionForExceedingWeightSum() {
        // Given - создаем метрику с весом 0.6
        CreateMetricRequest firstRequest = new CreateMetricRequest();
        firstRequest.setModelId(testModelId);
        firstRequest.setName("First Metric");
        firstRequest.setType(DataQualityMetric.Type.COMPLETENESS);
        firstRequest.setWeight(new BigDecimal("0.6"));
        firstRequest.setConfig(new HashMap<>());
        dataQualityService.createMetric(firstRequest);

        // Попытка создать вторую метрику с весом 0.5 (сумма будет 1.1)
        CreateMetricRequest secondRequest = new CreateMetricRequest();
        secondRequest.setModelId(testModelId);
        secondRequest.setName("Second Metric");
        secondRequest.setType(DataQualityMetric.Type.ACCURACY);
        secondRequest.setWeight(new BigDecimal("0.5"));
        secondRequest.setConfig(new HashMap<>());

        // When & Then
        assertThatThrownBy(() -> dataQualityService.createMetric(secondRequest))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Total weight");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дублировании имени метрики")
    void shouldThrowExceptionForDuplicateMetricName() {
        // Given
        CreateMetricRequest request = new CreateMetricRequest();
        request.setModelId(testModelId);
        request.setName("Duplicate Metric");
        request.setType(DataQualityMetric.Type.COMPLETENESS);
        request.setWeight(new BigDecimal("0.5"));
        request.setConfig(new HashMap<>());
        dataQualityService.createMetric(request);

        // Попытка создать метрику с тем же именем
        CreateMetricRequest duplicateRequest = new CreateMetricRequest();
        duplicateRequest.setModelId(testModelId);
        duplicateRequest.setName("Duplicate Metric");
        duplicateRequest.setType(DataQualityMetric.Type.ACCURACY);
        duplicateRequest.setWeight(new BigDecimal("0.3"));
        duplicateRequest.setConfig(new HashMap<>());

        // When & Then
        assertThatThrownBy(() -> dataQualityService.createMetric(duplicateRequest))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("already exists");
    }
}
