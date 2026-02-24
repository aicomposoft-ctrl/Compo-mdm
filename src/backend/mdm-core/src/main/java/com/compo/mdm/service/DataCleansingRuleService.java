package com.compo.mdm.service;

import com.compo.mdm.dto.CreateDataCleansingRuleRequest;
import com.compo.mdm.dto.DataCleansingRuleResponse;
import com.compo.mdm.dto.UpdateDataCleansingRuleRequest;
import com.compo.mdm.entity.DataCleansingRule;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.Model;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.repository.DataCleansingRuleRepository;
import com.compo.mdm.repository.DataSourceRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataCleansingRuleService {

    private final DataCleansingRuleRepository cleansingRuleRepository;
    private final DataSourceRepository dataSourceRepository;
    private final ModelRepository modelRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public DataCleansingRuleResponse createCleansingRule(CreateDataCleansingRuleRequest request, UUID userId) {
        log.debug("Creating data cleansing rule: {}", request.getName());

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        if (request.getTenantId() != null) {
            tenantId = request.getTenantId();
        }

        String ruleConfigJson = null;
        try {
            if (request.getRuleConfig() != null) {
                ruleConfigJson = objectMapper.writeValueAsString(request.getRuleConfig());
            }
        } catch (Exception e) {
            log.error("Failed to serialize ruleConfig to JSON for rule '{}': {}", request.getName(), e.getMessage(), e);
            throw new RuntimeException("Не удалось сериализовать конфигурацию правила очистки данных", e);
        }

        DataCleansingRule rule = DataCleansingRule.builder()
                .name(request.getName())
                .description(request.getDescription())
                .ruleType(request.getRuleType())
                .appliesTo(request.getAppliesTo() != null ? request.getAppliesTo() : DataCleansingRule.AppliesTo.ALL)
                .ruleConfig(ruleConfigJson)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .priority(request.getPriority() != null ? request.getPriority() : 0)
                .tenantId(tenantId)
                .createdBy(userId)
                .build();

        if (request.getModelId() != null) {
            Model model = modelRepository.findById(request.getModelId())
                    .orElseThrow(() -> new ResourceNotFoundException("Модель не найдена: " + request.getModelId()));
            rule.setModel(model);
        }

        if (request.getDataSourceId() != null) {
            DataSource dataSource = dataSourceRepository.findByIdAndTenantId(request.getDataSourceId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + request.getDataSourceId()));
            rule.setDataSource(dataSource);
        }

        rule = cleansingRuleRepository.save(rule);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.MODEL, // TODO: добавить DATA_CLEANSING_RULE в EntityType
                rule.getId(),
                rule.getName(),
                null,
                null
        );

        log.info("Data cleansing rule created: {} (id: {})", rule.getName(), rule.getId());
        return DataCleansingRuleResponse.fromEntity(rule, objectMapper);
    }

    @Transactional
    public DataCleansingRuleResponse updateCleansingRule(UUID id, UpdateDataCleansingRuleRequest request, UUID userId) {
        log.debug("Updating data cleansing rule: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataCleansingRule rule = cleansingRuleRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Правило очистки данных не найдено: " + id));

        if (request.getName() != null) {
            rule.setName(request.getName());
        }
        if (request.getDescription() != null) {
            rule.setDescription(request.getDescription());
        }
        if (request.getRuleType() != null) {
            rule.setRuleType(request.getRuleType());
        }
        if (request.getAppliesTo() != null) {
            rule.setAppliesTo(request.getAppliesTo());
        }
        if (request.getRuleConfig() != null) {
            try {
                String ruleConfigJson = objectMapper.writeValueAsString(request.getRuleConfig());
                rule.setRuleConfig(ruleConfigJson);
            } catch (Exception e) {
                log.error("Failed to serialize ruleConfig to JSON for rule '{}': {}", rule.getName(), e.getMessage(), e);
                throw new RuntimeException("Не удалось сериализовать конфигурацию правила очистки данных", e);
            }
        }
        if (request.getIsActive() != null) {
            rule.setIsActive(request.getIsActive());
        }
        if (request.getPriority() != null) {
            rule.setPriority(request.getPriority());
        }

        if (request.getModelId() != null) {
            Model model = modelRepository.findById(request.getModelId())
                    .orElseThrow(() -> new ResourceNotFoundException("Модель не найдена: " + request.getModelId()));
            rule.setModel(model);
        } else if (request.getModelId() == null && request.getModelId() == null) {
            // Если передано null, сбрасываем модель
            rule.setModel(null);
        }

        if (request.getDataSourceId() != null) {
            DataSource dataSource = dataSourceRepository.findByIdAndTenantId(request.getDataSourceId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + request.getDataSourceId()));
            rule.setDataSource(dataSource);
        }

        rule.setUpdatedBy(userId);
        rule = cleansingRuleRepository.save(rule);

        log.info("Data cleansing rule updated: {} (id: {})", rule.getName(), rule.getId());
        return DataCleansingRuleResponse.fromEntity(rule, objectMapper);
    }

    @Transactional(readOnly = true)
    public DataCleansingRuleResponse getCleansingRule(UUID id) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataCleansingRule rule = cleansingRuleRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Правило очистки данных не найдено: " + id));
        return DataCleansingRuleResponse.fromEntity(rule, objectMapper);
    }

    @Transactional(readOnly = true)
    public Page<DataCleansingRuleResponse> getAllCleansingRules(Pageable pageable, String search) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        Page<DataCleansingRule> rules;
        
        if (search != null && !search.trim().isEmpty()) {
            rules = cleansingRuleRepository.searchByTenantId(tenantId, search.trim(), pageable);
        } else {
            rules = cleansingRuleRepository.findByTenantId(tenantId, pageable);
        }
        
        return rules.map(r -> DataCleansingRuleResponse.fromEntity(r, objectMapper));
    }

    @Transactional(readOnly = true)
    public List<DataCleansingRuleResponse> getActiveCleansingRules(UUID modelId, UUID dataSourceId) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataCleansingRule> rules;

        if (modelId != null && dataSourceId != null) {
            rules = cleansingRuleRepository.findByModelIdAndDataSourceIdAndTenantIdAndIsActiveOrderByPriorityAsc(
                    modelId, dataSourceId, tenantId, true
            );
        } else if (modelId != null) {
            rules = cleansingRuleRepository.findByModelIdAndTenantIdAndIsActiveOrderByPriorityAsc(modelId, tenantId, true);
        } else if (dataSourceId != null) {
            rules = cleansingRuleRepository.findByDataSourceIdAndTenantIdAndIsActiveOrderByPriorityAsc(dataSourceId, tenantId, true);
        } else {
            rules = cleansingRuleRepository.findByTenantIdAndIsActiveOrderByPriorityAsc(tenantId, true);
        }

        return rules.stream()
                .map(r -> DataCleansingRuleResponse.fromEntity(r, objectMapper))
                .toList();
    }

    @Transactional
    public void deleteCleansingRule(UUID id, UUID userId) {
        log.debug("Deleting data cleansing rule: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataCleansingRule rule = cleansingRuleRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Правило очистки данных не найдено: " + id));

        String name = rule.getName();
        cleansingRuleRepository.delete(rule);

        log.info("Data cleansing rule deleted: {} (id: {})", name, id);
    }
}
