package com.compo.mdm.service;

import com.compo.mdm.dto.*;
import com.compo.mdm.entity.Record;
import com.compo.mdm.entity.RecordHierarchy;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecordHierarchyService {

    private final RecordHierarchyRepository recordHierarchyRepository;
    private final RecordHierarchyParentRepository recordHierarchyParentRepository;
    private final RecordRepository recordRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public RecordHierarchyResponse setParent(UUID recordId, UUID parentRecordId, String hierarchyType, UUID userId) {
        log.debug("Setting parent {} for record {} in hierarchy type {}", parentRecordId, recordId, hierarchyType);

        if (hierarchyType == null || hierarchyType.trim().isEmpty()) {
            hierarchyType = "default";
        }

        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));

        Record parentRecord = recordRepository.findById(parentRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Родительская запись с ID " + parentRecordId + " не найдена"));

        // Проверка, что записи принадлежат одной модели
        if (!record.getModel().getId().equals(parentRecord.getModel().getId())) {
            throw new ValidationException("Записи должны принадлежать одной модели");
        }

        // Проверка на цикл
        if (isCircularReference(parentRecordId, recordId, hierarchyType)) {
            throw new ValidationException("Невозможно создать цикл в иерархии");
        }

        // Проверка, что запись не является родителем самой себя
        if (recordId.equals(parentRecordId)) {
            throw new ValidationException("Запись не может быть родителем самой себя");
        }

        // Получаем или создаем иерархию
        RecordHierarchy hierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(recordId, hierarchyType)
                .orElse(null);

        Integer level = 0;
        String path = null;

        // Получаем иерархию родителя для вычисления уровня и пути
        RecordHierarchy parentHierarchyEntity = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(parentRecordId, hierarchyType)
                .orElse(null);

        if (parentHierarchyEntity != null) {
            level = parentHierarchyEntity.getLevel() + 1;
            path = (parentHierarchyEntity.getPath() != null ? parentHierarchyEntity.getPath() + "/" : "") + parentRecordId;
        } else {
            // Родитель - корневая запись
            level = 1;
            path = parentRecordId.toString();
        }

        if (hierarchy == null) {
            hierarchy = RecordHierarchy.builder()
                    .record(record)
                    .parentRecord(parentRecord)
                    .hierarchyType(hierarchyType)
                    .level(level)
                    .path(path)
                    .build();
        } else {
            hierarchy.setParentRecord(parentRecord);
            hierarchy.setLevel(level);
            hierarchy.setPath(path);
        }

        hierarchy = recordHierarchyRepository.save(hierarchy);

        // Обновляем path после сохранения
        if (hierarchy.getPath() == null) {
            hierarchy.setPath(hierarchy.getId().toString());
        } else {
            hierarchy.setPath(hierarchy.getPath() + "/" + recordId);
        }
        hierarchy = recordHierarchyRepository.save(hierarchy);

        // Обновляем уровни и пути всех потомков
        updateDescendantsLevels(recordId, hierarchyType, level + 1);

        log.info("Parent set successfully: record={}, parent={}, hierarchyType={}", recordId, parentRecordId, hierarchyType);
        return RecordHierarchyResponse.fromEntity(hierarchy);
    }

    @Transactional
    public void removeParent(UUID recordId, String hierarchyType) {
        log.debug("Removing parent for record {} in hierarchy type {}", recordId, hierarchyType);

        if (hierarchyType == null || hierarchyType.trim().isEmpty()) {
            hierarchyType = "default";
        }

        RecordHierarchy hierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(recordId, hierarchyType)
                .orElseThrow(() -> new ResourceNotFoundException("Иерархия для записи " + recordId + " не найдена"));

        UUID oldParentId = hierarchy.getParentRecord() != null ? hierarchy.getParentRecord().getId() : null;

        recordHierarchyRepository.delete(hierarchy);

        // Обновляем уровни и пути всех потомков
        if (oldParentId != null) {
            updateDescendantsLevels(recordId, hierarchyType, 0);
        }

        log.info("Parent removed successfully: record={}, hierarchyType={}", recordId, hierarchyType);
    }

    @Transactional(readOnly = true)
    public RecordHierarchyTreeResponse getHierarchyTree(UUID recordId, String hierarchyType) {
        log.debug("Getting hierarchy tree for record {} in hierarchy type {}", recordId, hierarchyType);

        if (hierarchyType == null || hierarchyType.trim().isEmpty()) {
            hierarchyType = "default";
        }

        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));

        RecordHierarchy hierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(recordId, hierarchyType)
                .orElse(null);

        List<UUID> parentIds = new ArrayList<>();
        List<UUID> childrenIds = new ArrayList<>();
        List<RecordHierarchyTreeResponse.RecordPathItem> pathFromRoot = new ArrayList<>();

        // Родители и путь от корня считаем только если у самой записи есть узел иерархии
        if (hierarchy != null) {
            if (hierarchy.getParentRecord() != null) {
                parentIds.add(hierarchy.getParentRecord().getId());
                getAllAncestors(hierarchy.getParentRecord().getId(), hierarchyType, parentIds);
            }
            pathFromRoot = getPathFromRoot(recordId, hierarchyType);
        }

        // Дочерние записи нужно показывать даже для корневых узлов, у которых нет своей иерархической записи
        List<RecordHierarchy> children = recordHierarchyRepository.findByParentRecord(record);
        final String finalHierarchyTypeForChildren = hierarchyType;
        childrenIds = children.stream()
                .filter(h -> finalHierarchyTypeForChildren.equals(h.getHierarchyType()))
                .map(h -> h.getRecord().getId())
                .collect(Collectors.toList());

        log.debug("Hierarchy tree calculated for record {}: parents={}, children={}, hierarchyType={}",
                recordId, parentIds.size(), childrenIds.size(), hierarchyType);

        return RecordHierarchyTreeResponse.builder()
                .recordId(recordId)
                .parentIds(parentIds)
                .childrenIds(childrenIds)
                .pathFromRoot(pathFromRoot)
                .hierarchyType(hierarchyType)
                .level(hierarchy != null ? hierarchy.getLevel() : 0)
                .build();
    }

    @Transactional(readOnly = true)
    public List<RecordHierarchyResponse> getChildren(UUID recordId, String hierarchyType) {
        if (hierarchyType == null || hierarchyType.trim().isEmpty()) {
            hierarchyType = "default";
        }

        final String finalHierarchyType = hierarchyType;
        Record parent = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));
        List<RecordHierarchy> children = recordHierarchyRepository.findByParentRecord(parent);
        return children.stream()
                .filter(h -> finalHierarchyType.equals(h.getHierarchyType()))
                .map(RecordHierarchyResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RecordHierarchyResponse> getParents(UUID recordId, String hierarchyType) {
        if (hierarchyType == null || hierarchyType.trim().isEmpty()) {
            hierarchyType = "default";
        }

        RecordHierarchy hierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(recordId, hierarchyType)
                .orElse(null);

        // Для MVP возвращаем только прямую связь: где текущая запись выступает ребёнком,
        // а parentRecordId указывает на её непосредственного родителя.
        List<RecordHierarchyResponse> parents = new ArrayList<>();
        if (hierarchy != null && hierarchy.getParentRecord() != null) {
            parents.add(RecordHierarchyResponse.fromEntity(hierarchy));
        }

        return parents;
    }

    private boolean isCircularReference(UUID parentId, UUID childId, String hierarchyType) {
        // Проверяем, не является ли childId предком parentId
        RecordHierarchy parentHierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(parentId, hierarchyType)
                .orElse(null);

        if (parentHierarchy == null) {
            return false;
        }

        if (parentHierarchy.getParentRecord() == null) {
            return false;
        }

        UUID grandParentId = parentHierarchy.getParentRecord().getId();
        if (grandParentId.equals(childId)) {
            return true;
        }

        return isCircularReference(grandParentId, childId, hierarchyType);
    }

    private void updateDescendantsLevels(UUID recordId, String hierarchyType, int newLevel) {
        Record parent = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));
        List<RecordHierarchy> children = recordHierarchyRepository.findByParentRecord(parent);
        final String finalHierarchyType = hierarchyType;
        final int finalNewLevel = newLevel;
        final UUID finalRecordId = recordId;
        for (RecordHierarchy child : children) {
            if (finalHierarchyType.equals(child.getHierarchyType())) {
                child.setLevel(finalNewLevel);
                String newPath = (child.getPath() != null && child.getPath().contains("/")) 
                        ? child.getPath().substring(0, child.getPath().lastIndexOf("/")) + "/" + finalRecordId + "/" + child.getRecord().getId()
                        : finalRecordId + "/" + child.getRecord().getId();
                child.setPath(newPath);
                recordHierarchyRepository.save(child);
                updateDescendantsLevels(child.getRecord().getId(), finalHierarchyType, finalNewLevel + 1);
            }
        }
    }

    private void getAllAncestors(UUID recordId, String hierarchyType, List<UUID> ancestors) {
        RecordHierarchy hierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(recordId, hierarchyType)
                .orElse(null);

        if (hierarchy != null && hierarchy.getParentRecord() != null) {
            UUID parentId = hierarchy.getParentRecord().getId();
            if (!ancestors.contains(parentId)) {
                ancestors.add(parentId);
                getAllAncestors(parentId, hierarchyType, ancestors);
            }
        }
    }

    private List<RecordHierarchyTreeResponse.RecordPathItem> getPathFromRoot(UUID recordId, String hierarchyType) {
        List<RecordHierarchyTreeResponse.RecordPathItem> path = new ArrayList<>();
        RecordHierarchy hierarchy = recordHierarchyRepository
                .findByRecordIdAndHierarchyType(recordId, hierarchyType)
                .orElse(null);

        if (hierarchy != null && hierarchy.getPath() != null) {
            String[] pathIds = hierarchy.getPath().split("/");
            for (String pathId : pathIds) {
                try {
                    UUID id = UUID.fromString(pathId);
                    Record record = recordRepository.findById(id).orElse(null);
                    if (record != null) {
                        String recordName = getRecordName(record);
                        path.add(RecordHierarchyTreeResponse.RecordPathItem.builder()
                                .recordId(id)
                                .recordName(recordName)
                                .build());
                    }
                } catch (IllegalArgumentException e) {
                    log.warn("Invalid UUID in path: {}", pathId);
                }
            }
        }

        // Добавляем саму запись в конец пути
        Record record = recordRepository.findById(recordId).orElse(null);
        if (record != null) {
            path.add(RecordHierarchyTreeResponse.RecordPathItem.builder()
                    .recordId(recordId)
                    .recordName(getRecordName(record))
                    .build());
        }

        return path;
    }

    private String getRecordName(Record record) {
        try {
            com.fasterxml.jackson.databind.JsonNode dataNode = objectMapper.readTree(record.getData());
            if (dataNode.has("header")) {
                return dataNode.get("header").asText();
            }
            if (dataNode.has("name")) {
                return dataNode.get("name").asText();
            }
            if (dataNode.has("title")) {
                return dataNode.get("title").asText();
            }
            // Берем первое непустое строковое значение
            var fields = dataNode.fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                if (entry.getValue().isTextual() && !entry.getValue().asText().trim().isEmpty()) {
                    return entry.getValue().asText();
                }
            }
        } catch (Exception e) {
            log.warn("Error parsing record data for name: {}", e.getMessage());
        }
        return record.getId().toString().substring(0, 8) + "...";
    }
}
