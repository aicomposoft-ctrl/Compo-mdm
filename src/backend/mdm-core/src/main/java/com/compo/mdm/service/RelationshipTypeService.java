package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRelationshipTypeRequest;
import com.compo.mdm.dto.RelationshipTypeResponse;
import com.compo.mdm.entity.RelationshipType;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.RelationshipTypeRepository;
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
public class RelationshipTypeService {

    private final RelationshipTypeRepository relationshipTypeRepository;
    private final UserRoleService userRoleService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public RelationshipTypeResponse createRelationshipType(CreateRelationshipTypeRequest request) {
        log.debug("Creating relationship type: {}", request.getName());

        // Валидация
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Name is required");
        }

        if (request.getDirectionType() == null) {
            throw new ValidationException("Direction type is required");
        }

        if (request.getCardinality() == null) {
            throw new ValidationException("Cardinality is required");
        }

        // Проверка уникальности имени
        if (relationshipTypeRepository.findByName(request.getName().trim()).isPresent()) {
            throw new ValidationException("Relationship type with this name already exists");
        }

        // Проверка прав доступа (только администратор)
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        List<com.compo.mdm.entity.Role> userRoles = userRoleService.getUserRoles(currentUserId);
        boolean isAdmin = userRoles.stream()
                .anyMatch(role -> role.getName().equals("ADMIN"));
        if (!isAdmin) {
            throw new ValidationException("Only administrators can create relationship types");
        }

        // Создание типа связи
        RelationshipType relationshipType = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name(request.getName().trim())
                .description(request.getDescription())
                .directionType(request.getDirectionType())
                .cardinality(request.getCardinality())
                .validationRules(serializeValidationRules(request.getValidationRules()))
                .isActive(true)
                .build();

        relationshipType = relationshipTypeRepository.save(relationshipType);

        // Логирование
        Map<String, Object> changes = new java.util.HashMap<>();
        changes.put("name", relationshipType.getName());
        changes.put("cardinality", relationshipType.getCardinality().toString());

        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.RELATIONSHIP_TYPE,
                relationshipType.getId(),
                "Relationship type: " + relationshipType.getName(),
                null,
                changes
        );

        return toResponse(relationshipType);
    }

    @Transactional(readOnly = true)
    public RelationshipTypeResponse getRelationshipTypeById(UUID id) {
        log.debug("Getting relationship type by ID: {}", id);
        RelationshipType relationshipType = relationshipTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Relationship type not found: " + id));
        return toResponse(relationshipType);
    }

    @Transactional(readOnly = true)
    public List<RelationshipTypeResponse> getAllRelationshipTypes() {
        log.debug("Getting all relationship types");
        return relationshipTypeRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RelationshipTypeResponse> getActiveRelationshipTypes() {
        log.debug("Getting active relationship types");
        return relationshipTypeRepository.findAllActive().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private RelationshipTypeResponse toResponse(RelationshipType relationshipType) {
        Map<String, Object> validationRules = null;
        if (relationshipType.getValidationRules() != null) {
            try {
                validationRules = objectMapper.readValue(relationshipType.getValidationRules(), Map.class);
            } catch (Exception e) {
                log.warn("Failed to deserialize validation rules for relationship type: {}", relationshipType.getId(), e);
            }
        }

        return RelationshipTypeResponse.builder()
                .id(relationshipType.getId())
                .name(relationshipType.getName())
                .description(relationshipType.getDescription())
                .directionType(relationshipType.getDirectionType())
                .cardinality(relationshipType.getCardinality())
                .validationRules(validationRules)
                .isActive(relationshipType.getIsActive())
                .createdAt(relationshipType.getCreatedAt())
                .updatedAt(relationshipType.getUpdatedAt())
                .build();
    }

    private String serializeValidationRules(Map<String, Object> validationRules) {
        if (validationRules == null || validationRules.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(validationRules);
        } catch (Exception e) {
            log.error("Failed to serialize validation rules", e);
            return null;
        }
    }
}
