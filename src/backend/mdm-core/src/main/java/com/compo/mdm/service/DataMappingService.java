package com.compo.mdm.service;

import com.compo.mdm.dto.CreateDataMappingRequest;
import com.compo.mdm.dto.DataMappingResponse;
import com.compo.mdm.dto.UpdateDataMappingRequest;
import com.compo.mdm.entity.DataMapping;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.Model;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.DataMappingRepository;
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
public class DataMappingService {

    private final DataMappingRepository dataMappingRepository;
    private final DataSourceRepository dataSourceRepository;
    private final ModelRepository modelRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public DataMappingResponse createDataMapping(CreateDataMappingRequest request, UUID userId) {
        log.debug("Creating data mapping: {}", request.getName());

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        if (request.getTenantId() != null) {
            tenantId = request.getTenantId();
        }

        // Проверка уникальности имени
        if (dataMappingRepository.existsByTenantIdAndDataSourceIdAndName(tenantId, request.getDataSourceId(), request.getName())) {
            throw new ValidationException("Маппинг с таким именем уже существует для этого источника данных");
        }

        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(request.getDataSourceId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + request.getDataSourceId()));

        Model model = modelRepository.findById(request.getModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Модель не найдена: " + request.getModelId()));

        String mappingRulesJson = null;
        String transformationRulesJson = null;
        String validationRulesJson = null;
        try {
            if (request.getMappingRules() != null) {
                mappingRulesJson = objectMapper.writeValueAsString(request.getMappingRules());
            }
            if (request.getTransformationRules() != null) {
                transformationRulesJson = objectMapper.writeValueAsString(request.getTransformationRules());
            }
            if (request.getValidationRules() != null) {
                validationRulesJson = objectMapper.writeValueAsString(request.getValidationRules());
            }
        } catch (Exception e) {
            log.error("Failed to serialize mapping rules for mapping '{}': {}", request.getName(), e.getMessage(), e);
            throw new RuntimeException("Не удалось сериализовать правила маппинга/трансформации", e);
        }

        DataMapping mapping = DataMapping.builder()
                .dataSource(dataSource)
                .model(model)
                .name(request.getName())
                .description(request.getDescription())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .mappingRules(mappingRulesJson)
                .transformationRules(transformationRulesJson)
                .validationRules(validationRulesJson)
                .tenantId(tenantId)
                .createdBy(userId)
                .build();

        mapping = dataMappingRepository.save(mapping);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.MODEL, // TODO: добавить DATA_MAPPING в EntityType
                mapping.getId(),
                mapping.getName(),
                null,
                null
        );

        log.info("Data mapping created: {} (id: {})", mapping.getName(), mapping.getId());
        return DataMappingResponse.fromEntity(mapping, objectMapper);
    }

    @Transactional
    public DataMappingResponse updateDataMapping(UUID id, UpdateDataMappingRequest request, UUID userId) {
        log.debug("Updating data mapping: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataMapping mapping = dataMappingRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Маппинг не найден: " + id));

        if (request.getName() != null) {
            // Проверка уникальности имени (если изменилось)
            if (!mapping.getName().equals(request.getName()) &&
                dataMappingRepository.existsByTenantIdAndDataSourceIdAndName(tenantId, mapping.getDataSource().getId(), request.getName())) {
                throw new ValidationException("Маппинг с таким именем уже существует для этого источника данных");
            }
            mapping.setName(request.getName());
        }

        if (request.getDescription() != null) {
            mapping.setDescription(request.getDescription());
        }

        if (request.getIsActive() != null) {
            mapping.setIsActive(request.getIsActive());
        }

        if (request.getMappingRules() != null) {
            try {
                String mappingRulesJson = objectMapper.writeValueAsString(request.getMappingRules());
                mapping.setMappingRules(mappingRulesJson);
            } catch (Exception e) {
                log.error("Failed to serialize mappingRules for mapping '{}': {}", mapping.getName(), e.getMessage(), e);
                throw new RuntimeException("Не удалось сериализовать правила маппинга", e);
            }
        }

        if (request.getTransformationRules() != null) {
            try {
                String transformationRulesJson = objectMapper.writeValueAsString(request.getTransformationRules());
                mapping.setTransformationRules(transformationRulesJson);
            } catch (Exception e) {
                log.error("Failed to serialize transformationRules for mapping '{}': {}", mapping.getName(), e.getMessage(), e);
                throw new RuntimeException("Не удалось сериализовать правила трансформации", e);
            }
        }

        if (request.getValidationRules() != null) {
            try {
                String validationRulesJson = objectMapper.writeValueAsString(request.getValidationRules());
                mapping.setValidationRules(validationRulesJson);
            } catch (Exception e) {
                log.error("Failed to serialize validationRules for mapping '{}': {}", mapping.getName(), e.getMessage(), e);
                throw new RuntimeException("Не удалось сериализовать правила валидации", e);
            }
        }

        if (request.getDataSourceId() != null) {
            DataSource dataSource = dataSourceRepository.findByIdAndTenantId(request.getDataSourceId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + request.getDataSourceId()));
            mapping.setDataSource(dataSource);
        }

        if (request.getModelId() != null) {
            Model model = modelRepository.findById(request.getModelId())
                    .orElseThrow(() -> new ResourceNotFoundException("Модель не найдена: " + request.getModelId()));
            mapping.setModel(model);
        }

        if (request.getTenantId() != null) {
            mapping.setTenantId(request.getTenantId());
        }

        mapping.setUpdatedBy(userId);
        mapping = dataMappingRepository.save(mapping);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.UPDATE,
                com.compo.mdm.entity.AuditLog.EntityType.MODEL, // TODO: добавить DATA_MAPPING в EntityType
                mapping.getId(),
                mapping.getName(),
                null,
                null
        );

        log.info("Data mapping updated: {} (id: {})", mapping.getName(), mapping.getId());
        return DataMappingResponse.fromEntity(mapping, objectMapper);
    }

    @Transactional(readOnly = true)
    public DataMappingResponse getDataMapping(UUID id) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataMapping mapping = dataMappingRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Маппинг не найден: " + id));
        return DataMappingResponse.fromEntity(mapping, objectMapper);
    }

    @Transactional(readOnly = true)
    public Page<DataMappingResponse> getAllDataMappings(Pageable pageable, String search) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        Page<DataMapping> mappings;
        
        if (search != null && !search.trim().isEmpty()) {
            mappings = dataMappingRepository.searchByTenantId(tenantId, search.trim(), pageable);
        } else {
            mappings = dataMappingRepository.findByTenantId(tenantId, pageable);
        }
        
        return mappings.map(m -> DataMappingResponse.fromEntity(m, objectMapper));
    }

    @Transactional(readOnly = true)
    public List<DataMappingResponse> getDataMappingsByDataSource(UUID dataSourceId) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataMapping> mappings = dataMappingRepository.findByDataSourceIdAndTenantId(dataSourceId, tenantId);
        return mappings.stream()
                .map(m -> DataMappingResponse.fromEntity(m, objectMapper))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DataMappingResponse> getDataMappingsByModel(UUID modelId) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataMapping> mappings = dataMappingRepository.findByModelIdAndTenantId(modelId, tenantId);
        return mappings.stream()
                .map(m -> DataMappingResponse.fromEntity(m, objectMapper))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DataMappingResponse> getActiveDataMappings() {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataMapping> mappings = dataMappingRepository.findByTenantIdAndIsActive(tenantId, true);
        return mappings.stream()
                .map(m -> DataMappingResponse.fromEntity(m, objectMapper))
                .toList();
    }

    @Transactional
    public void deleteDataMapping(UUID id, UUID userId) {
        log.debug("Deleting data mapping: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataMapping mapping = dataMappingRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Маппинг не найден: " + id));

        String name = mapping.getName();
        dataMappingRepository.delete(mapping);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.DELETE,
                com.compo.mdm.entity.AuditLog.EntityType.MODEL, // TODO: добавить DATA_MAPPING в EntityType
                id,
                name,
                null,
                null
        );

        log.info("Data mapping deleted: {} (id: {})", name, id);
    }
}
