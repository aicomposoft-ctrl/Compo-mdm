package com.compo.mdm.service;

import com.compo.mdm.dto.CreateModelRelationshipRuleRequest;
import com.compo.mdm.dto.ModelRelationshipRuleResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ModelRelationshipRuleService {

    private final ModelRelationshipRuleRepository modelRelationshipRuleRepository;
    private final ModelRepository modelRepository;
    private final RelationshipTypeRepository relationshipTypeRepository;
    private final PermissionService permissionService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public ModelRelationshipRuleResponse createRule(CreateModelRelationshipRuleRequest request) {
        log.debug("Creating model relationship rule: {} -> {}", request.getSourceModelId(), request.getTargetModelId());

        // Валидация
        if (request.getSourceModelId() == null) {
            throw new ValidationException("Source model ID is required");
        }
        if (request.getTargetModelId() == null) {
            throw new ValidationException("Target model ID is required");
        }
        if (request.getRelationshipTypeId() == null) {
            throw new ValidationException("Relationship type ID is required");
        }

        // Проверка существования моделей
        Model sourceModel = modelRepository.findById(request.getSourceModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Source model not found: " + request.getSourceModelId()));
        Model targetModel = modelRepository.findById(request.getTargetModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Target model not found: " + request.getTargetModelId()));

        // Проверка существования типа связи
        RelationshipType relationshipType = relationshipTypeRepository.findById(request.getRelationshipTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Relationship type not found: " + request.getRelationshipTypeId()));

        // Проверка уникальности правила
        if (modelRelationshipRuleRepository.findBySourceAndTargetAndType(
                request.getSourceModelId(),
                request.getTargetModelId(),
                request.getRelationshipTypeId()
        ).isPresent()) {
            throw new ValidationException("Rule for this combination already exists");
        }

        // Проверка прав доступа
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        if (!permissionService.checkPermission(currentUserId, Permission.ResourceType.MODEL, Permission.Action.UPDATE, request.getSourceModelId())) {
            throw new ValidationException("User does not have permission to create model relationship rules");
        }

        // Создание правила
        String validationRulesJson = null;
        if (request.getValidationRules() != null) {
            try {
                validationRulesJson = objectMapper.writeValueAsString(request.getValidationRules());
            } catch (Exception e) {
                log.warn("Failed to serialize validation rules", e);
            }
        }

        ModelRelationshipRule rule = ModelRelationshipRule.builder()
                .id(UUID.randomUUID())
                .sourceModel(sourceModel)
                .targetModel(targetModel)
                .relationshipType(relationshipType)
                .allowed(request.getAllowed())
                .maxConnections(request.getMaxConnections())
                .validationRules(validationRulesJson)
                .build();

        rule = modelRelationshipRuleRepository.save(rule);

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("sourceModelId", sourceModel.getId());
        changes.put("targetModelId", targetModel.getId());
        changes.put("allowed", request.getAllowed());

        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.MODEL_RELATIONSHIP_RULE,
                rule.getId(),
                "Model relationship rule: " + sourceModel.getName() + " -> " + targetModel.getName(),
                sourceModel.getId(),
                changes
        );

        return toResponse(rule);
    }

    @Transactional(readOnly = true)
    public ModelRelationshipRuleResponse getRuleById(UUID id) {
        log.debug("Getting model relationship rule by ID: {}", id);
        ModelRelationshipRule rule = modelRelationshipRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Model relationship rule not found: " + id));
        return toResponse(rule);
    }

    @Transactional(readOnly = true)
    public List<ModelRelationshipRuleResponse> getRulesByModelId(UUID modelId) {
        log.debug("Getting model relationship rules for model: {}", modelId);
        List<ModelRelationshipRule> sourceRules = modelRelationshipRuleRepository.findBySourceModelId(modelId);
        List<ModelRelationshipRule> targetRules = modelRelationshipRuleRepository.findByTargetModelId(modelId);
        
        List<ModelRelationshipRule> allRules = new java.util.ArrayList<>();
        allRules.addAll(sourceRules);
        allRules.addAll(targetRules);
        
        return allRules.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public void deleteRule(UUID id) {
        log.debug("Deleting model relationship rule: {}", id);
        ModelRelationshipRule rule = modelRelationshipRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Model relationship rule not found: " + id));
        
        UUID modelId = rule.getSourceModel().getId();
        modelRelationshipRuleRepository.delete(rule);
        
        auditLogService.logAction(
                AuditLog.ActionType.DELETE,
                AuditLog.EntityType.MODEL_RELATIONSHIP_RULE,
                id,
                "Model relationship rule deleted",
                modelId,
                null
        );
    }

    @Transactional(readOnly = true)
    public boolean validateRelationship(UUID sourceModelId, UUID targetModelId, UUID relationshipTypeId) {
        Optional<ModelRelationshipRule> rule = modelRelationshipRuleRepository.findBySourceAndTargetAndType(
                sourceModelId, targetModelId, relationshipTypeId
        );
        
        if (rule.isPresent()) {
            return rule.get().getAllowed();
        }
        
        // По умолчанию разрешено, если нет правила
        return true;
    }

    private ModelRelationshipRuleResponse toResponse(ModelRelationshipRule rule) {
        Map<String, Object> validationRules = null;
        if (rule.getValidationRules() != null) {
            try {
                validationRules = objectMapper.readValue(rule.getValidationRules(), Map.class);
            } catch (Exception e) {
                log.warn("Failed to deserialize validation rules", e);
            }
        }

        return ModelRelationshipRuleResponse.builder()
                .id(rule.getId())
                .sourceModelId(rule.getSourceModel().getId())
                .sourceModelName(rule.getSourceModel().getName())
                .targetModelId(rule.getTargetModel().getId())
                .targetModelName(rule.getTargetModel().getName())
                .relationshipTypeId(rule.getRelationshipType().getId())
                .relationshipTypeName(rule.getRelationshipType().getName())
                .cardinality(rule.getRelationshipType().getCardinality() != null ? 
                        rule.getRelationshipType().getCardinality().name() : null)
                .allowed(rule.getAllowed())
                .maxConnections(rule.getMaxConnections())
                .validationRules(validationRules)
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }
}
