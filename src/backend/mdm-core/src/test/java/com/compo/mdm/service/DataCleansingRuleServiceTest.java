package com.compo.mdm.service;

import com.compo.mdm.dto.CreateDataCleansingRuleRequest;
import com.compo.mdm.entity.DataCleansingRule;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.Model;
import com.compo.mdm.repository.DataCleansingRuleRepository;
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
@DisplayName("DataCleansingRuleService Unit Tests")
class DataCleansingRuleServiceTest {

    @Autowired
    private DataCleansingRuleService cleansingRuleService;

    @Autowired
    private DataCleansingRuleRepository cleansingRuleRepository;

    @Autowired
    private DataSourceRepository dataSourceRepository;

    @Autowired
    private ModelRepository modelRepository;

    private Model testModel;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        cleansingRuleRepository.deleteAll();
        dataSourceRepository.deleteAll();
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
    @DisplayName("Должен создать data cleansing rule")
    void shouldCreateCleansingRule() {
        // Given
        CreateDataCleansingRuleRequest request = new CreateDataCleansingRuleRequest();
        request.setName("Test Rule");
        request.setDescription("Test Description");
        request.setRuleType(DataCleansingRule.RuleType.VALIDATION);
        request.setAppliesTo(DataCleansingRule.AppliesTo.ALL);
        request.setRuleConfig(Map.of("field", "value", "minLength", 5));
        request.setIsActive(true);
        request.setPriority(1);

        // When
        var response = cleansingRuleService.createCleansingRule(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Rule");
        assertThat(response.getRuleType()).isEqualTo(DataCleansingRule.RuleType.VALIDATION);
    }

    @Test
    @DisplayName("Должен создать cleansing rule с правильными параметрами")
    void shouldCreateCleansingRuleWithCorrectParams() {
        // Given
        CreateDataCleansingRuleRequest request = new CreateDataCleansingRuleRequest();
        request.setName("Test Rule 2");
        request.setRuleType(DataCleansingRule.RuleType.NORMALIZATION);
        request.setRuleConfig(Map.of("field", "value"));
        request.setIsActive(true);

        // When
        var response = cleansingRuleService.createCleansingRule(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Rule 2");
        assertThat(response.getRuleType()).isEqualTo(DataCleansingRule.RuleType.NORMALIZATION);
    }
}
