package com.compo.mdm.service;

import com.compo.mdm.dto.BatchCreateRelationshipRequest;
import com.compo.mdm.dto.BatchCreateRelationshipResponse;
import com.compo.mdm.dto.CreateRelationshipRequest;
import com.compo.mdm.dto.EdgeResponse;
import com.compo.mdm.dto.GraphResponse;
import com.compo.mdm.dto.NodeResponse;
import com.compo.mdm.dto.RelationshipResponse;
import com.compo.mdm.dto.RelationshipTypeResponse;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.ModelRelationshipRule;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.entity.Record;
import com.compo.mdm.entity.Relationship;
import com.compo.mdm.entity.RelationshipType;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.ModelRelationshipRuleRepository;
import com.compo.mdm.repository.RecordRepository;
import com.compo.mdm.repository.RelationshipRepository;
import com.compo.mdm.repository.RelationshipTypeRepository;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.AuditLogService;
import com.compo.mdm.service.PermissionService;
import com.compo.mdm.service.RecordService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RelationshipService {

    private final RelationshipRepository relationshipRepository;
    private final RelationshipTypeRepository relationshipTypeRepository;
    private final RecordRepository recordRepository;
    private final ModelRelationshipRuleRepository modelRelationshipRuleRepository;
    private final PermissionService permissionService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final RecordService recordService;

    public RelationshipResponse createRelationship(CreateRelationshipRequest request) {
        log.debug("Creating relationship: {} -> {}", request.getSourceRecordId(), request.getTargetRecordId());

        // 1. Валидация
        if (request.getSourceRecordId() == null) {
            throw new ValidationException("Source record ID is required");
        }
        if (request.getTargetRecordId() == null) {
            throw new ValidationException("Target record ID is required");
        }
        if (request.getRelationshipTypeId() == null) {
            throw new ValidationException("Relationship type ID is required");
        }
        if (request.getSourceRecordId().equals(request.getTargetRecordId())) {
            throw new ValidationException("Source and target records cannot be the same");
        }

        // 2. Получение записей
        Record sourceRecord = recordRepository.findById(request.getSourceRecordId())
                .orElseThrow(() -> new ResourceNotFoundException("Source record not found: " + request.getSourceRecordId()));
        Record targetRecord = recordRepository.findById(request.getTargetRecordId())
                .orElseThrow(() -> new ResourceNotFoundException("Target record not found: " + request.getTargetRecordId()));

        // 3. Получение типа связи
        RelationshipType relationshipType = relationshipTypeRepository.findById(request.getRelationshipTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Relationship type not found: " + request.getRelationshipTypeId()));

        if (!relationshipType.getIsActive()) {
            throw new ValidationException("Relationship type is not active");
        }

        // 4. Проверка прав доступа
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        if (!permissionService.checkPermission(currentUserId, Permission.ResourceType.RELATIONSHIP, Permission.Action.CREATE, null)) {
            throw new ValidationException("User does not have permission to create relationships");
        }

        // 5. Проверка правил моделей
        Optional<ModelRelationshipRule> modelRule = modelRelationshipRuleRepository.findBySourceAndTargetAndType(
                sourceRecord.getModel().getId(),
                targetRecord.getModel().getId(),
                request.getRelationshipTypeId()
        );

        if (modelRule.isPresent() && !modelRule.get().getAllowed()) {
            throw new ValidationException("Relationship between these models is not allowed");
        }

        // 6. Проверка ограничений на количество связей
        if (modelRule.isPresent() && modelRule.get().getMaxConnections() != null) {
            long currentConnections = relationshipRepository.countBySourceAndType(
                    request.getSourceRecordId(),
                    request.getRelationshipTypeId()
            );
            if (currentConnections >= modelRule.get().getMaxConnections()) {
                throw new ValidationException("Maximum number of connections reached");
            }
        }

        // 7. Проверка существования связи
        Optional<Relationship> existing = relationshipRepository.findBySourceAndTargetAndType(
                request.getSourceRecordId(),
                request.getTargetRecordId(),
                request.getRelationshipTypeId()
        );
        if (existing.isPresent()) {
            throw new ValidationException("Relationship already exists");
        }

        // 8. Проверка циклических зависимостей (для иерархических связей)
        if (relationshipType.getCardinality() == RelationshipType.Cardinality.ONE_TO_MANY ||
            relationshipType.getCardinality() == RelationshipType.Cardinality.MANY_TO_MANY) {
            if (hasCycle(sourceRecord, targetRecord, relationshipType)) {
                throw new ValidationException("Creating this relationship would create a cycle");
            }
        }

        // 9. Создание связи
        String metadataJson = null;
        if (request.getMetadata() != null) {
            try {
                metadataJson = objectMapper.writeValueAsString(request.getMetadata());
            } catch (Exception e) {
                log.warn("Failed to serialize metadata", e);
            }
        }

        Relationship relationship = Relationship.builder()
                .id(UUID.randomUUID())
                .sourceRecord(sourceRecord)
                .targetRecord(targetRecord)
                .relationshipType(relationshipType)
                .direction(request.getDirection())
                .metadata(metadataJson)
                .createdBy(currentUserId)
                .build();

        relationship = relationshipRepository.save(relationship);

        // 10. Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("sourceRecordId", sourceRecord.getId());
        changes.put("targetRecordId", targetRecord.getId());
        changes.put("relationshipType", relationshipType.getName());

        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RELATIONSHIP,
                relationship.getId(),
                "Relationship: " + sourceRecord.getId() + " -> " + targetRecord.getId(),
                sourceRecord.getModel().getId(),
                changes
        );

        return toRelationshipResponse(relationship);
    }

    @Transactional(readOnly = true)
    public RelationshipResponse getRelationshipById(UUID id) {
        log.debug("Getting relationship by ID: {}", id);
        Relationship relationship = relationshipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Relationship not found: " + id));
        if (relationship.getDeletedAt() != null) {
            throw new ResourceNotFoundException("Relationship not found: " + id);
        }
        return toRelationshipResponse(relationship);
    }

    @Transactional(readOnly = true)
    public List<RelationshipResponse> getRelationshipsByRecordId(UUID recordId) {
        log.debug("Getting relationships for record: {}", recordId);
        List<Relationship> relationships = relationshipRepository.findByRecordId(recordId);
        return relationships.stream()
                .map(this::toRelationshipResponse)
                .collect(Collectors.toList());
    }

    public void deleteRelationship(UUID id) {
        log.debug("Deleting relationship: {}", id);

        Relationship relationship = relationshipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Relationship not found: " + id));

        if (relationship.getDeletedAt() != null) {
            throw new ResourceNotFoundException("Relationship not found: " + id);
        }

        // Проверка прав доступа
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        if (!permissionService.checkPermission(currentUserId, Permission.ResourceType.RELATIONSHIP, Permission.Action.DELETE, null)) {
            throw new ValidationException("User does not have permission to delete relationships");
        }

        // Soft delete
        relationship.setDeletedAt(LocalDateTime.now());
        relationshipRepository.save(relationship);

        // Логирование
        auditLogService.logAction(
                AuditLog.ActionType.DELETE,
                AuditLog.EntityType.RELATIONSHIP,
                id,
                "Relationship deleted",
                relationship.getSourceRecord().getModel().getId(),
                null
        );
    }

    public BatchCreateRelationshipResponse batchCreateRelationships(BatchCreateRelationshipRequest request) {
        log.debug("Batch creating relationships: {} sources -> 1 target", request.getSourceRecordIds().size());

        List<RelationshipResponse> createdRelationships = new ArrayList<>();
        List<BatchCreateRelationshipResponse.ErrorResponse> errors = new ArrayList<>();

        for (UUID sourceRecordId : request.getSourceRecordIds()) {
            try {
                CreateRelationshipRequest singleRequest = CreateRelationshipRequest.builder()
                        .sourceRecordId(sourceRecordId)
                        .targetRecordId(request.getTargetRecordId())
                        .relationshipTypeId(request.getRelationshipTypeId())
                        .direction(request.getDirection())
                        .metadata(request.getMetadata())
                        .build();

                RelationshipResponse relationship = createRelationship(singleRequest);
                createdRelationships.add(relationship);
            } catch (Exception e) {
                errors.add(BatchCreateRelationshipResponse.ErrorResponse.builder()
                        .recordId(sourceRecordId)
                        .errorMessage(e.getMessage())
                        .build());
            }
        }

        return BatchCreateRelationshipResponse.builder()
                .totalCount(request.getSourceRecordIds().size())
                .successCount(createdRelationships.size())
                .errorCount(errors.size())
                .createdRelationships(createdRelationships)
                .errors(errors)
                .build();
    }

    @Transactional(readOnly = true)
    public GraphResponse getRelationshipGraph(UUID recordId, Integer depth, UUID relationshipTypeFilter, UUID modelFilter) {
        log.debug("Getting relationship graph for record: {}, depth: {}", recordId, depth);

        if (depth == null) {
            depth = 2;
        }
        if (depth < 1 || depth > 5) {
            throw new ValidationException("Depth must be between 1 and 5");
        }

        Record centerRecord = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));

        Map<UUID, NodeResponse> nodes = new HashMap<>();
        List<EdgeResponse> edges = new ArrayList<>();
        Set<UUID> visited = new HashSet<>();

        // Добавление центрального узла
        NodeResponse centerNode = createNode(centerRecord, 0);
        nodes.put(centerRecord.getId(), centerNode);
        visited.add(centerRecord.getId());

        // Рекурсивный обход связей
        buildGraph(centerRecord.getId(), 0, depth, relationshipTypeFilter, modelFilter, nodes, edges, visited);

        return GraphResponse.builder()
                .nodes(new ArrayList<>(nodes.values()))
                .edges(edges)
                .centerNodeId(centerRecord.getId())
                .filteredNodeCount(nodes.size())
                .totalNodeCount((long) nodes.size())
                .build();
    }

    private void buildGraph(UUID currentRecordId, int currentLevel, int maxDepth,
                           UUID relationshipTypeFilter, UUID modelFilter,
                           Map<UUID, NodeResponse> nodes, List<EdgeResponse> edges, Set<UUID> visited) {
        if (currentLevel >= maxDepth) {
            return;
        }

        List<Relationship> outgoingRelationships = relationshipRepository.findBySourceRecordId(currentRecordId);

        for (Relationship relationship : outgoingRelationships) {
            if (relationshipTypeFilter != null && !relationship.getRelationshipType().getId().equals(relationshipTypeFilter)) {
                continue;
            }
            if (modelFilter != null && !relationship.getTargetRecord().getModel().getId().equals(modelFilter)) {
                continue;
            }

            Record targetRecord = relationship.getTargetRecord();
            if (!nodes.containsKey(targetRecord.getId())) {
                NodeResponse targetNode = createNode(targetRecord, currentLevel + 1);
                nodes.put(targetRecord.getId(), targetNode);
            }

            EdgeResponse edge = createEdge(relationship);
            edges.add(edge);

            if (!visited.contains(targetRecord.getId())) {
                visited.add(targetRecord.getId());
                buildGraph(targetRecord.getId(), currentLevel + 1, maxDepth, relationshipTypeFilter, modelFilter, nodes, edges, visited);
            }
        }

        // Обработка входящих связей
        List<Relationship> incomingRelationships = relationshipRepository.findByTargetRecordId(currentRecordId);
        for (Relationship relationship : incomingRelationships) {
            if (relationshipTypeFilter != null && !relationship.getRelationshipType().getId().equals(relationshipTypeFilter)) {
                continue;
            }
            if (modelFilter != null && !relationship.getSourceRecord().getModel().getId().equals(modelFilter)) {
                continue;
            }

            Record sourceRecord = relationship.getSourceRecord();
            if (!nodes.containsKey(sourceRecord.getId())) {
                NodeResponse sourceNode = createNode(sourceRecord, currentLevel + 1);
                nodes.put(sourceRecord.getId(), sourceNode);
            }

            EdgeResponse edge = createEdge(relationship);
            edges.add(edge);
        }
    }

    private boolean hasCycle(Record sourceRecord, Record targetRecord, RelationshipType relationshipType) {
        Set<UUID> visited = new HashSet<>();
        Set<UUID> recursionStack = new HashSet<>();
        return dfsCheckCycle(targetRecord.getId(), sourceRecord.getId(), relationshipType, visited, recursionStack);
    }

    private boolean dfsCheckCycle(UUID currentId, UUID targetId, RelationshipType relationshipType,
                                 Set<UUID> visited, Set<UUID> recursionStack) {
        if (currentId.equals(targetId)) {
            return true; // Цикл найден
        }

        visited.add(currentId);
        recursionStack.add(currentId);

        List<Relationship> outgoingRelationships = relationshipRepository.findBySourceAndType(currentId, relationshipType.getId());
        for (Relationship relationship : outgoingRelationships) {
            UUID nextRecordId = relationship.getTargetRecord().getId();
            if (!visited.contains(nextRecordId)) {
                if (dfsCheckCycle(nextRecordId, targetId, relationshipType, visited, recursionStack)) {
                    return true;
                }
            } else if (recursionStack.contains(nextRecordId)) {
                return true; // Цикл найден
            }
        }

        recursionStack.remove(currentId);
        return false;
    }

    private NodeResponse createNode(Record record, int level) {
        String recordName = extractRecordName(record);
        return NodeResponse.builder()
                .id(UUID.randomUUID()) // ID узла в графе
                .recordId(record.getId())
                .recordName(recordName)
                .modelId(record.getModel().getId())
                .modelName(record.getModel().getName())
                .level(level)
                .build();
    }

    private EdgeResponse createEdge(Relationship relationship) {
        Map<String, Object> metadata = null;
        if (relationship.getMetadata() != null) {
            try {
                metadata = objectMapper.readValue(relationship.getMetadata(), Map.class);
            } catch (Exception e) {
                log.warn("Failed to deserialize metadata", e);
            }
        }

        return EdgeResponse.builder()
                .id(relationship.getId())
                .sourceId(relationship.getSourceRecord().getId())
                .targetId(relationship.getTargetRecord().getId())
                .relationshipTypeId(relationship.getRelationshipType().getId())
                .relationshipTypeName(relationship.getRelationshipType().getName())
                .direction(relationship.getDirection())
                .metadata(metadata)
                .build();
    }

    private String extractRecordName(Record record) {
        try {
            Map<String, Object> data = objectMapper.readValue(record.getData(), Map.class);
            String[] nameFields = {"name", "title", "название", "наименование", "имя"};
            for (String field : nameFields) {
                if (data.containsKey(field) && data.get(field) != null) {
                    return data.get(field).toString();
                }
            }
            // Если не найдено, берем первое строковое значение
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                if (entry.getValue() instanceof String && !entry.getValue().toString().trim().isEmpty()) {
                    return entry.getValue().toString();
                }
            }
        } catch (Exception e) {
            log.debug("Failed to extract record name", e);
        }
        return "Record " + record.getId().toString().substring(0, 8);
    }

    private RelationshipResponse toRelationshipResponse(Relationship relationship) {
        String sourceRecordName = extractRecordName(relationship.getSourceRecord());
        String targetRecordName = extractRecordName(relationship.getTargetRecord());

        Map<String, Object> metadata = null;
        if (relationship.getMetadata() != null) {
            try {
                metadata = objectMapper.readValue(relationship.getMetadata(), Map.class);
            } catch (Exception e) {
                log.warn("Failed to deserialize metadata", e);
            }
        }

        RelationshipTypeResponse relationshipTypeResponse = RelationshipTypeResponse.builder()
                .id(relationship.getRelationshipType().getId())
                .name(relationship.getRelationshipType().getName())
                .description(relationship.getRelationshipType().getDescription())
                .directionType(relationship.getRelationshipType().getDirectionType())
                .cardinality(relationship.getRelationshipType().getCardinality())
                .isActive(relationship.getRelationshipType().getIsActive())
                .createdAt(relationship.getRelationshipType().getCreatedAt())
                .updatedAt(relationship.getRelationshipType().getUpdatedAt())
                .build();

        return RelationshipResponse.builder()
                .id(relationship.getId())
                .sourceRecordId(relationship.getSourceRecord().getId())
                .sourceRecordName(sourceRecordName)
                .sourceModelId(relationship.getSourceRecord().getModel().getId())
                .targetRecordId(relationship.getTargetRecord().getId())
                .targetRecordName(targetRecordName)
                .targetModelId(relationship.getTargetRecord().getModel().getId())
                .relationshipType(relationshipTypeResponse)
                .direction(relationship.getDirection())
                .metadata(metadata)
                .createdAt(relationship.getCreatedAt())
                .createdBy(relationship.getCreatedBy())
                .build();
    }
}
