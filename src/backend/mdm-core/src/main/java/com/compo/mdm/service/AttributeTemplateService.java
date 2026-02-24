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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AttributeTemplateService {

    private final AttributeTemplateRepository templateRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    public AttributeTemplateResponse createTemplate(CreateAttributeTemplateRequest request) {
        log.debug("Creating attribute template: {}", request.getName());

        // Валидация
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Name is required");
        }

        if (request.getDataType() == null) {
            throw new ValidationException("Data type is required");
        }

        // Проверка уникальности
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        if (templateRepository.findByNameAndCreatedBy(request.getName().trim(), currentUserId).isPresent()) {
            throw new ValidationException("Template with this name already exists");
        }

        // Создание шаблона
        AttributeTemplate template = AttributeTemplate.builder()
                .id(UUID.randomUUID())
                .name(request.getName().trim())
                .dataType(Attribute.AttributeType.valueOf(request.getDataType()))
                .description(request.getDescription())
                .validationRulesJson(serializeValidationRules(request.getValidationRules()))
                .unit(request.getUnit())
                .createdBy(currentUserId)
                .usageCount(0)
                .build();

        template = templateRepository.save(template);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.ATTRIBUTE_TEMPLATE,
                template.getId(),
                "Attribute template created: " + template.getName(),
                null,
                null
        );

        return toResponse(template);
    }

    @Transactional(readOnly = true)
    public AttributeTemplateResponse getTemplateById(UUID id) {
        log.debug("Getting attribute template by ID: {}", id);
        AttributeTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + id));
        return toResponse(template);
    }

    @Transactional(readOnly = true)
    public List<AttributeTemplateResponse> getTemplatesByUser() {
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        log.debug("Getting templates for user: {}", currentUserId);
        return templateRepository.findByCreatedBy(currentUserId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AttributeTemplateResponse> searchTemplates(String searchQuery) {
        log.debug("Searching templates with query: {}", searchQuery);
        if (searchQuery == null || searchQuery.trim().isEmpty()) {
            return templateRepository.findAllOrderByUsageCountDesc().stream()
                    .map(this::toResponse)
                    .collect(Collectors.toList());
        }
        return templateRepository.searchByNameOrDescription(searchQuery.trim()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public void incrementUsage(UUID templateId) {
        log.debug("Incrementing usage count for template: {}", templateId);
        AttributeTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + templateId));
        template.setUsageCount(template.getUsageCount() + 1);
        templateRepository.save(template);
    }

    public void deleteTemplate(UUID templateId) {
        log.debug("Deleting attribute template: {}", templateId);
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        AttributeTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + templateId));

        // Проверка прав (только создатель или администратор)
        if (!template.getCreatedBy().equals(currentUserId) && !SecurityUtils.isAdmin()) {
            throw new ValidationException("Only template creator or admin can delete");
        }

        templateRepository.delete(template);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.DELETE,
                com.compo.mdm.entity.AuditLog.EntityType.ATTRIBUTE_TEMPLATE,
                templateId,
                "Attribute template deleted: " + template.getName(),
                null,
                null
        );
    }

    private String serializeValidationRules(Map<String, Object> rules) {
        if (rules == null || rules.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(rules);
        } catch (Exception e) {
            log.warn("Failed to serialize validation rules", e);
            return null;
        }
    }

    private Map<String, Object> deserializeValidationRules(String json) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.warn("Failed to deserialize validation rules", e);
            return null;
        }
    }

    private AttributeTemplateResponse toResponse(AttributeTemplate template) {
        return AttributeTemplateResponse.builder()
                .id(template.getId())
                .name(template.getName())
                .dataType(template.getDataType().name())
                .description(template.getDescription())
                .validationRules(deserializeValidationRules(template.getValidationRulesJson()))
                .unit(template.getUnit())
                .createdBy(template.getCreatedBy())
                .usageCount(template.getUsageCount())
                .createdAt(template.getCreatedAt())
                .updatedAt(template.getUpdatedAt())
                .build();
    }
}
