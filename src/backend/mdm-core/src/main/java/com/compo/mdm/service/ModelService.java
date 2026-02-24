package com.compo.mdm.service;

import com.compo.mdm.dto.CreateAttributeRequest;
import com.compo.mdm.dto.CreateModelRequest;
import com.compo.mdm.dto.ModelResponse;
import com.compo.mdm.dto.UpdateModelRequest;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.Model;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ModelService {

    private final ModelRepository modelRepository;
    private final AttributeRepository attributeRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public ModelResponse createModel(CreateModelRequest request, UUID userId) {
        log.debug("Creating model: {}", request.getName());

        // Валидация названия модели
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Название модели обязательно для заполнения");
        }
        
        if (request.getName().trim().length() < 2) {
            throw new ValidationException("Название модели должно содержать минимум 2 символа");
        }
        
        if (request.getName().trim().length() > 255) {
            throw new ValidationException("Название модели не должно превышать 255 символов");
        }

        // Проверка уникальности названия
        if (modelRepository.existsByNameAndTenantId(request.getName().trim(), null)) {
            throw new ValidationException("Модель с названием '" + request.getName() + "' уже существует");
        }

        // Создание модели
        Model model = Model.builder()
                .name(request.getName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .version(1)
                .createdBy(userId)
                .build();

        model = modelRepository.save(model);

        // Создание атрибутов
        if (request.getAttributes() != null && !request.getAttributes().isEmpty()) {
            for (CreateAttributeRequest attrRequest : request.getAttributes()) {
                validateAttribute(attrRequest, model.getId());

                Attribute attribute = Attribute.builder()
                        .model(model)
                        .name(attrRequest.getName().trim())
                        .type(attrRequest.getType())
                        .required(attrRequest.getRequired())
                        .uniqueConstraint(attrRequest.getUniqueConstraint())
                        .unit(attrRequest.getUnit() != null ? attrRequest.getUnit().trim() : null)
                        .enumValues(attrRequest.getEnumValues() != null ? attrRequest.getEnumValues().trim() : null)
                        .compositeSchema(attrRequest.getCompositeSchema() != null ? attrRequest.getCompositeSchema().trim() : null)
                        .defaultValue(attrRequest.getDefaultValue() != null ? attrRequest.getDefaultValue().trim() : null)
                        .validationRules(attrRequest.getValidationRules() != null ? attrRequest.getValidationRules().trim() : null)
                        .description(attrRequest.getDescription() != null ? attrRequest.getDescription().trim() : null)
                        .build();

                // Установка reference_model_id для reference типов
                if ((attrRequest.getType() == Attribute.AttributeType.REFERENCE ||
                     attrRequest.getType() == Attribute.AttributeType.REFERENCE_ARRAY) &&
                    attrRequest.getReferenceModelId() != null) {
                    Model referenceModel = modelRepository.findById(attrRequest.getReferenceModelId())
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Reference модель с ID " + attrRequest.getReferenceModelId() + " не найдена"));
                    attribute.setReferenceModel(referenceModel);
                }

                // Добавляем атрибут в коллекцию модели (важно для orphanRemoval)
                model.getAttributes().add(attribute);
            }
        }

        // Сохраняем модель с атрибутами (каскадное сохранение)
        model = modelRepository.save(model);

        log.info("Model created successfully: {} (id: {})", model.getName(), model.getId());
        return toModelResponse(model);
    }

    @Transactional(readOnly = true)
    public ModelResponse getModelById(UUID id) {
        Model model = modelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + id + " не найдена"));
        // Загружаем атрибуты явно для избежания lazy loading exception
        model.getAttributes().size();
        return toModelResponse(model);
    }

    @Transactional(readOnly = true)
    public List<ModelResponse> getAllModels() {
        List<Model> models = modelRepository.findAll();
        // Загружаем атрибуты для всех моделей
        models.forEach(model -> model.getAttributes().size());
        return models.stream()
                .map(this::toModelResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ModelResponse updateModel(UUID id, UpdateModelRequest request, UUID userId) {
        log.debug("Updating model: {}", id);

        // Шаг 1: Проверка существования модели
        Model model = modelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + id + " не найдена"));

        // Шаг 2: Обновление базовой информации
        if (request.getName() != null) {
            String trimmedName = request.getName().trim();
            if (trimmedName.isEmpty()) {
                throw new ValidationException("Название модели не может быть пустым");
            }
            if (trimmedName.length() < 2) {
                throw new ValidationException("Название модели должно содержать минимум 2 символа");
            }
            if (trimmedName.length() > 255) {
                throw new ValidationException("Название модели не должно превышать 255 символов");
            }
            
            // Проверка уникальности (исключая текущую модель)
            if (!model.getName().equals(trimmedName) && 
                modelRepository.existsByNameAndTenantId(trimmedName, null)) {
                throw new ValidationException("Модель с названием '" + trimmedName + "' уже существует");
            }
            
            model.setName(trimmedName);
        }

        if (request.getDescription() != null) {
            model.setDescription(request.getDescription().trim());
        }

        // Шаг 3: Обработка атрибутов
        if (request.getAttributes() != null) {
            updateAttributes(model, request.getAttributes(), userId);
        }

        // Шаг 4: Подготовка данных для аудита
        Map<String, Object> auditChanges = new HashMap<>();
        Map<String, Object> before = new HashMap<>();
        Map<String, Object> after = new HashMap<>();
        List<String> changedFields = new ArrayList<>();

        if (request.getName() != null && !request.getName().trim().equals(model.getName())) {
            before.put("name", model.getName());
            after.put("name", request.getName().trim());
            changedFields.add("name");
        }
        if (request.getDescription() != null) {
            String oldDesc = model.getDescription();
            String newDesc = request.getDescription().trim();
            if (!newDesc.equals(oldDesc != null ? oldDesc : "")) {
                before.put("description", oldDesc);
                after.put("description", newDesc);
                changedFields.add("description");
            }
        }

        if (!changedFields.isEmpty()) {
            auditChanges.put("changedFields", changedFields);
            auditChanges.put("before", before);
            auditChanges.put("after", after);
            auditChanges.put("fieldDetails", new HashMap<>());
            // Добавляем детали для каждого измененного поля
            Map<String, Object> fieldDetails = new HashMap<>();
            changedFields.forEach(field -> {
                Map<String, Object> detail = new HashMap<>();
                detail.put("oldValue", before.get(field));
                detail.put("newValue", after.get(field));
                fieldDetails.put(field, detail);
            });
            auditChanges.put("fieldDetails", fieldDetails);
        }

        // Шаг 5: Увеличение версии и обновление метаданных
        model.setVersion(model.getVersion() + 1);

        // Шаг 6: Сохранение
        model = modelRepository.save(model);

        // Шаг 7: Логирование изменений
        if (!auditChanges.isEmpty()) {
            auditLogService.logAction(
                    AuditLog.ActionType.UPDATE,
                    AuditLog.EntityType.MODEL,
                    model.getId(),
                    model.getName(),
                    null,
                    auditChanges
            );
        }

        log.info("Model updated successfully: {} (id: {}, version: {})", model.getName(), model.getId(), model.getVersion());
        return toModelResponse(model);
    }

    private void updateAttributes(Model model, List<UpdateModelRequest.UpdateAttributeRequest> attributeRequests, UUID userId) {
        // Получаем существующие атрибуты
        List<Attribute> existingAttributes = new ArrayList<>(model.getAttributes());
        
        // Собираем ID атрибутов из запроса
        List<UUID> requestedAttributeIds = attributeRequests.stream()
                .filter(req -> req.getId() != null)
                .map(UpdateModelRequest.UpdateAttributeRequest::getId)
                .collect(Collectors.toList());

        // Атрибуты для удаления (есть в БД, но нет в запросе)
        List<Attribute> attributesToRemove = existingAttributes.stream()
                .filter(attr -> !requestedAttributeIds.contains(attr.getId()))
                .collect(Collectors.toList());

        // TODO: Проверка на наличие данных в удаляемых атрибутах
        // Пока просто удаляем (в будущем можно добавить проверку)

        // Удаляем атрибуты из коллекции (orphanRemoval сработает автоматически)
        model.getAttributes().removeAll(attributesToRemove);

        // Обрабатываем атрибуты из запроса
        for (UpdateModelRequest.UpdateAttributeRequest attrRequest : attributeRequests) {
            if (attrRequest.getId() != null) {
                // Обновление существующего атрибута
                Attribute existingAttr = existingAttributes.stream()
                        .filter(attr -> attr.getId().equals(attrRequest.getId()))
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Атрибут с ID " + attrRequest.getId() + " не найден"));

                updateAttribute(existingAttr, attrRequest, model.getId());
            } else {
                // Создание нового атрибута
                createAttributeFromUpdateRequest(model, attrRequest, model.getId());
            }
        }
    }

    private void updateAttribute(Attribute attribute, UpdateModelRequest.UpdateAttributeRequest request, UUID modelId) {
        // Обновляем только переданные поля
        if (request.getName() != null) {
            String trimmedName = request.getName().trim();
            if (trimmedName.isEmpty()) {
                throw new ValidationException("Название атрибута не может быть пустым");
            }
            
            // Проверка уникальности имени (если изменилось)
            if (!attribute.getName().equals(trimmedName) &&
                attributeRepository.existsByModelIdAndName(modelId, trimmedName)) {
                throw new ValidationException(
                        "Атрибут с названием '" + trimmedName + "' уже существует в модели");
            }
            
            attribute.setName(trimmedName);
        }

        if (request.getType() != null) {
            // TODO: Проверка совместимости типа с существующими данными
            attribute.setType(request.getType());
        }

        if (request.getRequired() != null) {
            attribute.setRequired(request.getRequired());
        }

        if (request.getUniqueConstraint() != null) {
            attribute.setUniqueConstraint(request.getUniqueConstraint());
        }

        if (request.getUnit() != null) {
            attribute.setUnit(request.getUnit().trim());
        }

        if (request.getDescription() != null) {
            attribute.setDescription(request.getDescription().trim());
        }

        if (request.getEnumValues() != null) {
            attribute.setEnumValues(request.getEnumValues().trim());
        }

        if (request.getCompositeSchema() != null) {
            attribute.setCompositeSchema(request.getCompositeSchema().trim());
        }

        if (request.getDefaultValue() != null) {
            attribute.setDefaultValue(request.getDefaultValue().trim());
        }

        if (request.getValidationRules() != null) {
            attribute.setValidationRules(request.getValidationRules().trim());
        }

        // Обновление reference модели
        if (request.getReferenceModelId() != null) {
            Model referenceModel = modelRepository.findById(request.getReferenceModelId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reference модель с ID " + request.getReferenceModelId() + " не найдена"));
            attribute.setReferenceModel(referenceModel);
        }
    }

    private void createAttributeFromUpdateRequest(Model model, UpdateModelRequest.UpdateAttributeRequest request, UUID modelId) {
        // Валидация нового атрибута
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Название атрибута обязательно для заполнения");
        }

        if (request.getType() == null) {
            throw new ValidationException("Тип атрибута обязателен");
        }

        // Проверка уникальности имени
        if (attributeRepository.existsByModelIdAndName(modelId, request.getName().trim())) {
            throw new ValidationException(
                    "Атрибут с названием '" + request.getName() + "' уже существует в модели");
        }

        // Валидация для reference типов
        if ((request.getType() == Attribute.AttributeType.REFERENCE ||
             request.getType() == Attribute.AttributeType.REFERENCE_ARRAY) &&
            request.getReferenceModelId() == null) {
            throw new ValidationException(
                    "Для атрибута типа " + request.getType() + " необходимо указать referenceModelId");
        }

        // Валидация для enum типа
        if (request.getType() == Attribute.AttributeType.ENUM &&
            (request.getEnumValues() == null || request.getEnumValues().trim().isEmpty())) {
            throw new ValidationException("Для атрибута типа ENUM необходимо указать enumValues");
        }

        // Валидация для composite типа
        if (request.getType() == Attribute.AttributeType.COMPOSITE &&
            (request.getCompositeSchema() == null || request.getCompositeSchema().trim().isEmpty())) {
            throw new ValidationException("Для атрибута типа COMPOSITE необходимо указать compositeSchema");
        }

        // Создание атрибута
        Attribute attribute = Attribute.builder()
                .model(model)
                .name(request.getName().trim())
                .type(request.getType())
                .required(request.getRequired() != null ? request.getRequired() : false)
                .uniqueConstraint(request.getUniqueConstraint() != null ? request.getUniqueConstraint() : false)
                .unit(request.getUnit() != null ? request.getUnit().trim() : null)
                .enumValues(request.getEnumValues() != null ? request.getEnumValues().trim() : null)
                .compositeSchema(request.getCompositeSchema() != null ? request.getCompositeSchema().trim() : null)
                .defaultValue(request.getDefaultValue() != null ? request.getDefaultValue().trim() : null)
                .validationRules(request.getValidationRules() != null ? request.getValidationRules().trim() : null)
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .build();

        // Установка reference модели
        if (request.getReferenceModelId() != null) {
            Model referenceModel = modelRepository.findById(request.getReferenceModelId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reference модель с ID " + request.getReferenceModelId() + " не найдена"));
            attribute.setReferenceModel(referenceModel);
        }

        // Добавляем атрибут в коллекцию модели
        model.getAttributes().add(attribute);
    }

    private void validateAttribute(CreateAttributeRequest request, UUID modelId) {
        // Валидация названия атрибута
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Название атрибута обязательно для заполнения");
        }
        
        if (request.getName().trim().length() > 255) {
            throw new ValidationException("Название атрибута не должно превышать 255 символов");
        }
        
        // Проверка уникальности имени атрибута в рамках модели
        if (attributeRepository.existsByModelIdAndName(modelId, request.getName().trim())) {
            throw new ValidationException(
                    "Атрибут с названием '" + request.getName() + "' уже существует в модели");
        }

        // Валидация для reference типов
        if ((request.getType() == Attribute.AttributeType.REFERENCE ||
             request.getType() == Attribute.AttributeType.REFERENCE_ARRAY) &&
            request.getReferenceModelId() == null) {
            throw new ValidationException(
                    "Для атрибута типа " + request.getType() + " необходимо указать referenceModelId");
        }

        // Валидация для enum типа
        if (request.getType() == Attribute.AttributeType.ENUM &&
            (request.getEnumValues() == null || request.getEnumValues().trim().isEmpty())) {
            throw new ValidationException("Для атрибута типа ENUM необходимо указать enumValues");
        }

        // Валидация для composite типа
        if (request.getType() == Attribute.AttributeType.COMPOSITE &&
            (request.getCompositeSchema() == null || request.getCompositeSchema().trim().isEmpty())) {
            throw new ValidationException("Для атрибута типа COMPOSITE необходимо указать compositeSchema");
        }
    }

    private ModelResponse toModelResponse(Model model) {
        List<ModelResponse.AttributeResponse> attributeResponses = new ArrayList<>();
        if (model.getAttributes() != null) {
            attributeResponses = model.getAttributes().stream()
                    .map(attr -> {
                        UUID referenceModelId = null;
                        try {
                            if (attr.getReferenceModel() != null) {
                                referenceModelId = attr.getReferenceModel().getId();
                            }
                        } catch (Exception e) {
                            log.warn("Error accessing referenceModel for attribute {}: {}", 
                                    attr.getName(), e.getMessage());
                        }
                        return ModelResponse.AttributeResponse.builder()
                                .id(attr.getId())
                                .name(attr.getName())
                                .type(attr.getType() != null ? attr.getType().name() : null)
                                .required(attr.getRequired())
                                .uniqueConstraint(attr.getUniqueConstraint())
                                .unit(attr.getUnit())
                                .referenceModelId(referenceModelId)
                                .enumValues(attr.getEnumValues())
                                .compositeSchema(attr.getCompositeSchema())
                                .defaultValue(attr.getDefaultValue())
                                .validationRules(attr.getValidationRules())
                                .description(attr.getDescription())
                                .build();
                    })
                    .collect(Collectors.toList());
        }

        return ModelResponse.builder()
                .id(model.getId())
                .name(model.getName())
                .description(model.getDescription())
                .version(model.getVersion())
                .tenantId(model.getTenantId())
                .attributes(attributeResponses)
                .createdAt(model.getCreatedAt())
                .createdBy(model.getCreatedBy())
                .build();
    }
}
