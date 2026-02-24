package com.compo.mdm.service;

import com.compo.mdm.dto.ModelRelationshipRuleResponse;
import com.compo.mdm.dto.SaveLayoutRequest;
import com.compo.mdm.dto.ValidateModelRequest;
import com.compo.mdm.dto.ValidationResult;
import com.compo.mdm.dto.VisualModelStructureResponse;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.ModelLayout;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.repository.ModelLayoutRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ModelVisualService {

    private final ModelRepository modelRepository;
    private final ModelLayoutRepository modelLayoutRepository;
    private final RelationshipService relationshipService;
    private final ModelRelationshipRuleService modelRelationshipRuleService;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public VisualModelStructureResponse getVisualStructure(UUID modelId, boolean includeRelationships) {
        log.debug("Getting visual structure for model: {}, includeRelationships: {}", modelId, includeRelationships);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + modelId));

        // Загрузить layout, если есть
        Optional<ModelLayout> layoutOpt = modelLayoutRepository.findByModelId(modelId);
        ModelLayout layout = layoutOpt.orElse(null);

        // Преобразовать модель в визуальную структуру
        VisualModelStructureResponse.VisualModelNode modelNode = convertModelToNode(model, layout);

        // Загрузить связанные модели, если нужно
        List<VisualModelStructureResponse.VisualModelNode> relatedModels = new ArrayList<>();
        List<VisualModelStructureResponse.VisualRelationshipEdge> relationships = new ArrayList<>();

        if (includeRelationships) {
            // Загрузить правила связей для текущей модели
            List<ModelRelationshipRuleResponse> rules = 
                    modelRelationshipRuleService.getRulesByModelId(modelId);
            
            // Собрать уникальные ID связанных моделей
            Set<UUID> relatedModelIds = new HashSet<>();
            for (ModelRelationshipRuleResponse rule : rules) {
                if (!rule.getSourceModelId().equals(modelId)) {
                    relatedModelIds.add(rule.getSourceModelId());
                }
                if (!rule.getTargetModelId().equals(modelId)) {
                    relatedModelIds.add(rule.getTargetModelId());
                }
            }
            
            // Загрузить связанные модели и преобразовать в узлы
            Map<UUID, Model> relatedModelsMap = new HashMap<>();
            for (UUID relatedModelId : relatedModelIds) {
                Optional<Model> relatedModelOpt = modelRepository.findById(relatedModelId);
                if (relatedModelOpt.isPresent()) {
                    relatedModelsMap.put(relatedModelId, relatedModelOpt.get());
                }
            }
            
            // Расположить связанные модели вокруг основной модели
            Float centerX = layout != null ? layout.getModelPositionX() : 960.0f;
            Float centerY = layout != null ? layout.getModelPositionY() : 540.0f;
            double radius = 400.0; // Расстояние от центра до связанных моделей
            int relatedCount = relatedModelsMap.size();
            double angleStep = relatedCount > 0 ? (2 * Math.PI) / relatedCount : 0;
            double angle = 0;
            
            for (Map.Entry<UUID, Model> entry : relatedModelsMap.entrySet()) {
                Model relatedModel = entry.getValue();
                double rad = Math.toRadians(Math.toDegrees(angle));
                Float x = (float) (centerX + radius * Math.cos(rad));
                Float y = (float) (centerY + radius * Math.sin(rad));
                
                VisualModelStructureResponse.VisualModelNode relatedNode = 
                        VisualModelStructureResponse.VisualModelNode.builder()
                                .id(relatedModel.getId())
                                .name(relatedModel.getName())
                                .description(relatedModel.getDescription())
                                .attributes(new ArrayList<>()) // Атрибуты связанных моделей не показываем для упрощения
                                .position(VisualModelStructureResponse.Position.builder()
                                        .x(x)
                                        .y(y)
                                        .build())
                                .build();
                
                relatedModels.add(relatedNode);
                angle += angleStep;
            }
            
            // Создать рёбра для связей
            for (ModelRelationshipRuleResponse rule : rules) {
                UUID sourceId = rule.getSourceModelId();
                UUID targetId = rule.getTargetModelId();
                
                // Создаём рёбра только для правил, где текущая модель участвует
                if (sourceId.equals(modelId) || targetId.equals(modelId)) {
                    VisualModelStructureResponse.VisualRelationshipEdge edge = 
                            VisualModelStructureResponse.VisualRelationshipEdge.builder()
                                    .id(rule.getId())
                                    .sourceModelId(sourceId)
                                    .targetModelId(targetId)
                                    .relationshipType(rule.getRelationshipTypeName()) // Используем имя типа связи
                                    .relationshipTypeName(rule.getRelationshipTypeName())
                                    .cardinality(rule.getCardinality()) // Добавляем cardinality
                                    .build();
                    
                    relationships.add(edge);
                }
            }
        }

        // Загрузить layout данные
        VisualModelStructureResponse.LayoutData layoutData = null;
        if (layout != null) {
            layoutData = VisualModelStructureResponse.LayoutData.builder()
                    .modelPosition(VisualModelStructureResponse.Position.builder()
                            .x(layout.getModelPositionX())
                            .y(layout.getModelPositionY())
                            .build())
                    .attributePositions(deserializeAttributePositions(layout.getAttributePositionsJson()))
                    .build();
        } else {
            // Layout по умолчанию
            layoutData = VisualModelStructureResponse.LayoutData.builder()
                    .modelPosition(VisualModelStructureResponse.Position.builder()
                            .x(960.0f)
                            .y(540.0f)
                            .build())
                    .attributePositions(new HashMap<>())
                    .build();
        }

        return VisualModelStructureResponse.builder()
                .model(modelNode)
                .relatedModels(relatedModels)
                .relationships(relationships)
                .layout(layoutData)
                .build();
    }

    public void saveLayout(UUID modelId, SaveLayoutRequest request) {
        log.debug("Saving layout for model: {}", modelId);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + modelId));

        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();

        Optional<ModelLayout> existingLayoutOpt = modelLayoutRepository.findByModelId(modelId);

        ModelLayout layout;
        if (existingLayoutOpt.isPresent()) {
            layout = existingLayoutOpt.get();
            layout.setModelPositionX(request.getModelPosition().getX());
            layout.setModelPositionY(request.getModelPosition().getY());
            layout.setAttributePositionsJson(serializeAttributePositions(request.getAttributePositions()));
        } else {
            layout = ModelLayout.builder()
                    .id(UUID.randomUUID())
                    .model(model)
                    .modelPositionX(request.getModelPosition().getX())
                    .modelPositionY(request.getModelPosition().getY())
                    .attributePositionsJson(serializeAttributePositions(request.getAttributePositions()))
                    .createdBy(currentUserId)
                    .build();
        }

        modelLayoutRepository.save(layout);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.UPDATE,
                com.compo.mdm.entity.AuditLog.EntityType.MODEL,
                modelId,
                "Model layout saved",
                modelId,
                null
        );
    }

    @Transactional(readOnly = true)
    public ValidationResult validateModelStructure(ValidateModelRequest request) {
        log.debug("Validating model structure: {}", request.getName());

        List<ValidationResult.ValidationError> errors = new ArrayList<>();

        // Валидация модели
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            errors.add(ValidationResult.ValidationError.builder()
                    .field("name")
                    .message("Название модели обязательно")
                    .build());
        } else if (request.getName().trim().length() < 2) {
            errors.add(ValidationResult.ValidationError.builder()
                    .field("name")
                    .message("Название должно быть минимум 2 символа")
                    .build());
        } else if (request.getName().trim().length() > 255) {
            errors.add(ValidationResult.ValidationError.builder()
                    .field("name")
                    .message("Название не должно превышать 255 символов")
                    .build());
        }

        // Валидация атрибутов
        if (request.getAttributes() == null || request.getAttributes().isEmpty()) {
            errors.add(ValidationResult.ValidationError.builder()
                    .field("attributes")
                    .message("Модель должна содержать хотя бы один атрибут")
                    .build());
        } else {
            Set<String> attributeNames = new HashSet<>();
            for (int i = 0; i < request.getAttributes().size(); i++) {
                ValidateModelRequest.ValidateAttributeRequest attr = request.getAttributes().get(i);
                String fieldPrefix = "attributes[" + i + "]";

                // Проверка названия
                if (attr.getName() == null || attr.getName().trim().isEmpty()) {
                    errors.add(ValidationResult.ValidationError.builder()
                            .field(fieldPrefix + ".name")
                            .message("Название атрибута обязательно")
                            .build());
                } else {
                    // Проверка уникальности
                    if (attributeNames.contains(attr.getName())) {
                        errors.add(ValidationResult.ValidationError.builder()
                                .field(fieldPrefix + ".name")
                                .message("Название атрибута должно быть уникальным")
                                .build());
                    } else {
                        attributeNames.add(attr.getName());
                    }
                }

                // Проверка типа данных
                if (attr.getDataType() == null) {
                    errors.add(ValidationResult.ValidationError.builder()
                            .field(fieldPrefix + ".dataType")
                            .message("Тип данных обязателен")
                            .build());
                } else {
                    try {
                        Attribute.AttributeType.valueOf(attr.getDataType());
                    } catch (IllegalArgumentException e) {
                        errors.add(ValidationResult.ValidationError.builder()
                                .field(fieldPrefix + ".dataType")
                                .message("Недопустимый тип данных: " + attr.getDataType())
                                .build());
                    }
                }

                // Валидация единиц измерения (только для числовых типов)
                if (attr.getUnit() != null) {
                    if (!attr.getDataType().equals("INTEGER") && !attr.getDataType().equals("FLOAT")) {
                        errors.add(ValidationResult.ValidationError.builder()
                                .field(fieldPrefix + ".unit")
                                .message("Единицы измерения доступны только для числовых типов")
                                .build());
                    }
                }
            }
        }

        if (errors.isEmpty()) {
            return ValidationResult.success();
        } else {
            return ValidationResult.failure(errors);
        }
    }

    private VisualModelStructureResponse.VisualModelNode convertModelToNode(Model model, ModelLayout layout) {
        Float x = layout != null ? layout.getModelPositionX() : 960.0f;
        Float y = layout != null ? layout.getModelPositionY() : 540.0f;

        List<VisualModelStructureResponse.VisualAttributeNode> attributeNodes = new ArrayList<>();
        Map<String, VisualModelStructureResponse.Position> attributePositions = new HashMap<>();

        if (layout != null) {
            attributePositions = deserializeAttributePositions(layout.getAttributePositionsJson());
        }

        // Расположить атрибуты по кругу, если нет сохраненных позиций
        int attributeCount = model.getAttributes() != null ? model.getAttributes().size() : 0;
        double angleStep = attributeCount > 0 ? 360.0 / attributeCount : 0;
        double radius = 150.0;
        double angle = 0;

        if (model.getAttributes() != null) {
            for (Attribute attribute : model.getAttributes()) {
                VisualModelStructureResponse.Position position;
                String attrId = attribute.getId().toString();

                if (attributePositions.containsKey(attrId)) {
                    position = attributePositions.get(attrId);
                } else {
                    // Вычислить позицию по кругу
                    double rad = Math.toRadians(angle);
                    position = VisualModelStructureResponse.Position.builder()
                            .x((float) (x + radius * Math.cos(rad)))
                            .y((float) (y + radius * Math.sin(rad)))
                            .build();
                }

                VisualModelStructureResponse.VisualAttributeNode attrNode =
                        VisualModelStructureResponse.VisualAttributeNode.builder()
                                .id(attribute.getId())
                                .name(attribute.getName())
                                .dataType(attribute.getType().name())
                                .required(attribute.getRequired())
                                .uniqueConstraint(attribute.getUniqueConstraint())
                                .validationRules(deserializeValidationRules(attribute.getValidationRules()))
                                .unit(attribute.getUnit())
                                .description(attribute.getDescription())
                                .position(position)
                                .parentModelId(model.getId())
                                .build();

                attributeNodes.add(attrNode);
                angle += angleStep;
            }
        }

        return VisualModelStructureResponse.VisualModelNode.builder()
                .id(model.getId())
                .name(model.getName())
                .description(model.getDescription())
                .attributes(attributeNodes)
                .position(VisualModelStructureResponse.Position.builder()
                        .x(x)
                        .y(y)
                        .build())
                .build();
    }

    private String serializeAttributePositions(Map<String, SaveLayoutRequest.Position> positions) {
        if (positions == null || positions.isEmpty()) {
            return "{}";
        }
        try {
            Map<String, Map<String, Float>> serialized = new HashMap<>();
            for (Map.Entry<String, SaveLayoutRequest.Position> entry : positions.entrySet()) {
                Map<String, Float> pos = new HashMap<>();
                pos.put("x", entry.getValue().getX());
                pos.put("y", entry.getValue().getY());
                serialized.put(entry.getKey(), pos);
            }
            return objectMapper.writeValueAsString(serialized);
        } catch (Exception e) {
            log.warn("Failed to serialize attribute positions", e);
            return "{}";
        }
    }

    private Map<String, VisualModelStructureResponse.Position> deserializeAttributePositions(String json) {
        if (json == null || json.trim().isEmpty() || json.equals("{}")) {
            return new HashMap<>();
        }
        try {
            Map<String, Map<String, Float>> deserialized = objectMapper.readValue(json, Map.class);
            Map<String, VisualModelStructureResponse.Position> positions = new HashMap<>();
            for (Map.Entry<String, Map<String, Float>> entry : deserialized.entrySet()) {
                Map<String, Float> pos = entry.getValue();
                positions.put(entry.getKey(), VisualModelStructureResponse.Position.builder()
                        .x(pos.get("x"))
                        .y(pos.get("y"))
                        .build());
            }
            return positions;
        } catch (Exception e) {
            log.warn("Failed to deserialize attribute positions", e);
            return new HashMap<>();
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
}
