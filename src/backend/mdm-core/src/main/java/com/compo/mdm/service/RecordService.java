package com.compo.mdm.service;

import com.compo.mdm.dto.*;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Record;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.entity.RecordVersion;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RecordRepository;
import com.compo.mdm.repository.RecordVersionRepository;
import com.compo.mdm.repository.RecordTaxonomyAssignmentRepository;
import com.compo.mdm.repository.TaxonomyCategoryRepository;
import com.compo.mdm.entity.TaxonomyCategory;
import com.compo.mdm.entity.RecordTaxonomyAssignment;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecordService {

    private final RecordRepository recordRepository;
    private final ModelRepository modelRepository;
    private final AttributeRepository attributeRepository;
    private final RecordVersionRepository recordVersionRepository;
    private final RecordTaxonomyAssignmentRepository recordTaxonomyAssignmentRepository;
    private final TaxonomyCategoryRepository taxonomyCategoryRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public RecordResponse createRecord(UUID modelId, CreateRecordRequest request, UUID userId) {
        log.debug("Creating record for model: {}", modelId);

        // Шаг 1: Проверка существования модели
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        // Шаг 2: Загрузка атрибутов модели
        List<Attribute> attributes = attributeRepository.findByModelId(modelId);

        // Шаг 3: Валидация данных записи
        validateRecordData(request.getData(), attributes, modelId);

        // Шаг 4: Нормализация данных
        Map<String, Object> normalizedData = normalizeRecordData(request.getData(), attributes);

        // Шаг 5: Проверка уникальности для атрибутов с uniqueConstraint
        checkUniqueness(normalizedData, attributes, modelId);

        // Шаг 6: Создание объекта записи
        String dataJson = convertToJson(normalizedData);
        Record record = Record.builder()
                .model(model)
                .data(dataJson)
                .version(1)
                .status("active")
                .createdBy(userId)
                .build();

        // Шаг 7: Сохранение в БД
        record = recordRepository.save(record);

        // Шаг 8: Сохранение первой версии
        saveRecordVersion(record, new ArrayList<>(), userId);

        // Шаг 9: Логирование действия
        Map<String, Object> changes = new HashMap<>();
        changes.put("action", "created");
        changes.put("data", normalizedData);
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.RECORD,
                record.getId(),
                extractRecordName(normalizedData),
                modelId,
                changes
        );

        log.info("Record created successfully: model={}, id={}", modelId, record.getId());
        return RecordResponse.fromEntity(record, objectMapper);
    }

    @Transactional(readOnly = true)
    public RecordResponse getRecordById(UUID id) {
        Record record = recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + id + " не найдена"));
        return RecordResponse.fromEntity(record, objectMapper);
    }

    @Transactional(readOnly = true)
    public List<RecordResponse> getRecordsByModelId(UUID modelId) {
        List<Record> records = recordRepository.findActiveByModelId(modelId);
        return records.stream()
                .map(record -> RecordResponse.fromEntity(record, objectMapper))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<RecordResponse> searchRecords(UUID modelId, SearchRecordsParams params) {
        log.debug("Searching records for model: {}, params: {}", modelId, params);

        // Валидация параметров
        params.validate();

        // Проверка существования модели
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        // Получаем все записи модели
        List<Record> allRecords = recordRepository.findByModelId(modelId);

        // Фильтрация по статусу
        List<Record> filteredRecords = filterByStatus(allRecords, params.getStatus());

        // Поиск по тексту
        if (params.getSearch() != null && !params.getSearch().trim().isEmpty()) {
            filteredRecords = filterBySearch(filteredRecords, params.getSearch().trim());
        }

        // Фильтрация по атрибутам
        if (params.getFilters() != null && !params.getFilters().isEmpty()) {
            filteredRecords = filterByAttributes(filteredRecords, params.getFilters(), modelId);
        }

        // Фильтрация по категории таксономии
        if (params.getCategoryId() != null) {
            filteredRecords = filterByCategory(filteredRecords, params.getCategoryId(), params.getIncludeChildren());
        }

        // Сортировка
        filteredRecords = sortRecords(filteredRecords, params.getSort(), params.getOrder());

        // Пагинация
        long totalElements = filteredRecords.size();
        int totalPages = (int) Math.ceil((double) totalElements / params.getSize());
        int fromIndex = params.getPage() * params.getSize();
        int toIndex = Math.min(fromIndex + params.getSize(), filteredRecords.size());
        
        List<Record> pagedRecords = fromIndex < filteredRecords.size() 
                ? filteredRecords.subList(fromIndex, toIndex)
                : Collections.emptyList();

        // Преобразование в DTO
        List<RecordResponse> content = pagedRecords.stream()
                .map(record -> RecordResponse.fromEntity(record, objectMapper))
                .toList();

        // Создание ответа с пагинацией
        PagedResponse.PageInfo pageInfo = PagedResponse.PageInfo.builder()
                .number(params.getPage())
                .size(params.getSize())
                .totalElements(totalElements)
                .totalPages(totalPages)
                .build();

        return PagedResponse.<RecordResponse>builder()
                .content(content)
                .page(pageInfo)
                .build();
    }

    private List<Record> filterByStatus(List<Record> records, String status) {
        if (status == null || "all".equals(status)) {
            return records;
        } else if ("active".equals(status)) {
            return records.stream()
                    .filter(r -> !"deleted".equals(r.getStatus()))
                    .collect(Collectors.toList());
        } else if ("deleted".equals(status)) {
            return records.stream()
                    .filter(r -> "deleted".equals(r.getStatus()))
                    .collect(Collectors.toList());
        }
        return records;
    }

    private List<Record> filterBySearch(List<Record> records, String searchTerm) {
        String lowerSearch = searchTerm.toLowerCase();
        return records.stream()
                .filter(record -> {
                    try {
                        String dataStr = record.getData().toLowerCase();
                        return dataStr.contains(lowerSearch);
                    } catch (Exception e) {
                        log.warn("Error searching in record {}: {}", record.getId(), e.getMessage());
                        return false;
                    }
                })
                .collect(Collectors.toList());
    }

    private List<Record> filterByAttributes(List<Record> records, Map<String, Map<String, String>> filters, UUID modelId) {
        List<Attribute> attributes = attributeRepository.findByModelId(modelId);
        Map<String, Attribute> attributeMap = attributes.stream()
                .collect(Collectors.toMap(Attribute::getName, attr -> attr));

        return records.stream()
                .filter(record -> {
                    try {
                        Map<String, Object> data = objectMapper.readValue(record.getData(), Map.class);
                        for (Map.Entry<String, Map<String, String>> filterEntry : filters.entrySet()) {
                            String attributeName = filterEntry.getKey();
                            Map<String, String> operators = filterEntry.getValue();
                            
                            Attribute attribute = attributeMap.get(attributeName);
                            if (attribute == null) {
                                continue; // Игнорируем несуществующие атрибуты
                            }

                            Object value = data.get(attributeName);
                            if (value == null) {
                                // Если значение null, проверяем операторы, которые это учитывают
                                if (!operators.containsKey("is_null") && !operators.containsKey("not_null")) {
                                    return false;
                                }
                                continue;
                            }

                            for (Map.Entry<String, String> operatorEntry : operators.entrySet()) {
                                String operator = operatorEntry.getKey();
                                String filterValue = operatorEntry.getValue();
                                
                                if (!matchesFilter(value, operator, filterValue, attribute)) {
                                    return false;
                                }
                            }
                        }
                        return true;
                    } catch (Exception e) {
                        log.warn("Error filtering record {}: {}", record.getId(), e.getMessage());
                        return false;
                    }
                })
                .collect(Collectors.toList());
    }

    private boolean matchesFilter(Object value, String operator, String filterValue, Attribute attribute) {
        try {
            switch (operator) {
                case "equals":
                    return value.toString().equals(filterValue);
                case "not_equals":
                    return !value.toString().equals(filterValue);
                case "contains":
                    return value.toString().toLowerCase().contains(filterValue.toLowerCase());
                case "gte":
                    if (value instanceof Number && isNumeric(filterValue)) {
                        return ((Number) value).doubleValue() >= Double.parseDouble(filterValue);
                    }
                    return false;
                case "lte":
                    if (value instanceof Number && isNumeric(filterValue)) {
                        return ((Number) value).doubleValue() <= Double.parseDouble(filterValue);
                    }
                    return false;
                case "gt":
                    if (value instanceof Number && isNumeric(filterValue)) {
                        return ((Number) value).doubleValue() > Double.parseDouble(filterValue);
                    }
                    return false;
                case "lt":
                    if (value instanceof Number && isNumeric(filterValue)) {
                        return ((Number) value).doubleValue() < Double.parseDouble(filterValue);
                    }
                    return false;
                case "in":
                    String[] values = filterValue.split(",");
                    String valueStr = value.toString();
                    for (String v : values) {
                        if (v.trim().equals(valueStr)) {
                            return true;
                        }
                    }
                    return false;
                case "not_in":
                    String[] notInValues = filterValue.split(",");
                    String notInValueStr = value.toString();
                    for (String v : notInValues) {
                        if (v.trim().equals(notInValueStr)) {
                            return false;
                        }
                    }
                    return true;
                default:
                    return true; // Неизвестный оператор - пропускаем
            }
        } catch (Exception e) {
            log.warn("Error matching filter {} {} {}: {}", value, operator, filterValue, e.getMessage());
            return false;
        }
    }

    private boolean isNumeric(String str) {
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private List<Record> filterByCategory(List<Record> records, UUID categoryId, Boolean includeChildren) {
        if (categoryId == null) {
            return records;
        }

        // Получаем ID записей, привязанных к категории
        List<UUID> recordIds = getRecordIdsByCategory(categoryId, includeChildren != null && includeChildren);

        // Фильтруем записи по ID
        return records.stream()
                .filter(record -> recordIds.contains(record.getId()))
                .collect(Collectors.toList());
    }

    private List<UUID> getRecordIdsByCategory(UUID categoryId, boolean includeChildren) {
        List<UUID> recordIds = new ArrayList<>();

        if (includeChildren) {
            // Получаем все категории, которые являются потомками данной
            TaxonomyCategory category = taxonomyCategoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Категория с ID " + categoryId + " не найдена"));

            // Получаем все категории-потомки через path
            String pathPrefix = category.getPath() != null ? category.getPath() + "/" + categoryId : categoryId.toString();
            List<TaxonomyCategory> descendantCategories = taxonomyCategoryRepository.findByPathStartingWith(pathPrefix + "/");
            descendantCategories.add(category);

            // Получаем все привязки для категорий-потомков
            for (TaxonomyCategory cat : descendantCategories) {
                List<RecordTaxonomyAssignment> assignments = recordTaxonomyAssignmentRepository.findByCategoryId(cat.getId());
                recordIds.addAll(assignments.stream()
                        .map(a -> a.getRecord().getId())
                        .collect(Collectors.toList()));
            }
        } else {
            List<RecordTaxonomyAssignment> assignments = recordTaxonomyAssignmentRepository.findByCategoryId(categoryId);
            recordIds = assignments.stream()
                    .map(a -> a.getRecord().getId())
                    .collect(Collectors.toList());
        }

        return recordIds.stream().distinct().collect(Collectors.toList());
    }

    private List<Record> sortRecords(List<Record> records, String sortField, String order) {
        boolean ascending = "asc".equalsIgnoreCase(order);
        
        // Создаем новый список для сортировки, чтобы не модифицировать исходный
        List<Record> sortedRecords = new ArrayList<>(records);
        
        sortedRecords.sort((r1, r2) -> {
            try {
                Object v1 = getSortValue(r1, sortField);
                Object v2 = getSortValue(r2, sortField);
                
                if (v1 == null && v2 == null) return 0;
                if (v1 == null) return ascending ? -1 : 1;
                if (v2 == null) return ascending ? 1 : -1;
                
                int comparison = 0;
                if (v1 instanceof Comparable && v2 instanceof Comparable) {
                    @SuppressWarnings("unchecked")
                    Comparable<Object> c1 = (Comparable<Object>) v1;
                    comparison = c1.compareTo(v2);
                } else {
                    comparison = v1.toString().compareTo(v2.toString());
                }
                
                return ascending ? comparison : -comparison;
            } catch (Exception e) {
                log.warn("Error sorting records: {}", e.getMessage());
                return 0;
            }
        });
        
        return sortedRecords;
    }

    private Object getSortValue(Record record, String sortField) {
        try {
            // Специальные поля метаданных
            switch (sortField) {
                case "createdAt":
                    return record.getCreatedAt();
                case "updatedAt":
                    return record.getUpdatedAt() != null ? record.getUpdatedAt() : record.getCreatedAt();
                case "version":
                    return record.getVersion();
                case "status":
                    return record.getStatus();
                default:
                    // Поле из данных записи
                    Map<String, Object> data = objectMapper.readValue(record.getData(), Map.class);
                    return data.get(sortField);
            }
        } catch (Exception e) {
            log.warn("Error getting sort value for field {}: {}", sortField, e.getMessage());
            return null;
        }
    }

    @Transactional
    public RecordResponse updateRecord(UUID modelId, UUID id, UpdateRecordRequest request, UUID userId) {
        log.debug("Updating record: model={}, id={}", modelId, id);

        // Шаг 1: Проверка существования записи
        Record record = recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + id + " не найдена"));

        // Шаг 2: Проверка, что запись принадлежит модели
        if (!record.getModel().getId().equals(modelId)) {
            throw new ResourceNotFoundException("Запись с ID " + id + " не найдена в модели " + modelId);
        }

        // Шаг 3: Проверка статуса записи (не должна быть удалена)
        if ("deleted".equals(record.getStatus())) {
            throw new ResourceNotFoundException("Запись с ID " + id + " удалена");
        }

        // Шаг 4: Загрузка атрибутов модели
        List<Attribute> attributes = attributeRepository.findByModelId(modelId);

        // Шаг 5: Получение текущих данных записи
        Map<String, Object> currentData = getCurrentData(record);

        // Шаг 6: Объединение данных (для PUT - полная замена)
        Map<String, Object> updatedData = new HashMap<>(request.getData());

        // Шаг 7: Валидация данных записи (с исключением текущей записи для уникальности)
        validateRecordDataForUpdate(updatedData, attributes, modelId, id);

        // Шаг 8: Нормализация данных
        Map<String, Object> normalizedData = normalizeRecordData(updatedData, attributes);

        // Шаг 9: Проверка уникальности для атрибутов с uniqueConstraint (исключая текущую запись)
        checkUniquenessForUpdate(normalizedData, attributes, modelId, id);

        // Шаг 10: Определение измененных полей
        List<String> changedFields = getChangedFields(currentData, normalizedData);

        // Шаг 11: Сохранение текущей версии перед обновлением (с информацией об изменениях)
        saveRecordVersion(record, changedFields, userId);

        // Шаг 12: Обновление объекта записи
        String dataJson = convertToJson(normalizedData);
        record.setData(dataJson);
        record.setVersion(record.getVersion() + 1);
        record.setUpdatedBy(userId);

        // Шаг 13: Сохранение в БД
        record = recordRepository.save(record);

        // Шаг 14: Логирование действия
        Map<String, Object> changes = new HashMap<>();
        changes.put("action", "updated");
        changes.put("changedFields", changedFields);
        changes.put("before", currentData);
        changes.put("after", normalizedData);
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.RECORD,
                record.getId(),
                extractRecordName(normalizedData),
                modelId,
                changes
        );

        log.info("Record updated successfully: model={}, id={}, version={}", modelId, record.getId(), record.getVersion());
        return RecordResponse.fromEntity(record, objectMapper);
    }

    @Transactional
    public void deleteRecord(UUID modelId, UUID id, UUID userId) {
        log.debug("Deleting record: model={}, id={}", modelId, id);

        // Шаг 1: Проверка существования записи
        Record record = recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + id + " не найдена"));

        // Шаг 2: Проверка, что запись принадлежит модели
        if (!record.getModel().getId().equals(modelId)) {
            throw new ResourceNotFoundException("Запись с ID " + id + " не найдена в модели " + modelId);
        }

        // Шаг 3: Проверка, что запись еще не удалена
        if ("deleted".equals(record.getStatus())) {
            throw new ResourceNotFoundException("Запись с ID " + id + " уже удалена");
        }

        // Шаг 4: Soft delete - устанавливаем статус "deleted"
        record.setStatus("deleted");
        record.setUpdatedBy(userId);
        recordRepository.save(record);

        // Шаг 5: Логирование действия
        Map<String, Object> currentData = getCurrentData(record);
        Map<String, Object> changes = new HashMap<>();
        changes.put("action", "deleted");
        changes.put("data", currentData);
        auditLogService.logAction(
                AuditLog.ActionType.DELETE,
                AuditLog.EntityType.RECORD,
                record.getId(),
                extractRecordName(currentData),
                modelId,
                changes
        );

        log.info("Record deleted successfully: model={}, id={}", modelId, id);
    }

    private Map<String, Object> getCurrentData(Record record) {
        try {
            return objectMapper.readValue(record.getData(), Map.class);
        } catch (Exception e) {
            log.warn("Error parsing current record data: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    private void validateRecordDataForUpdate(Map<String, Object> data, List<Attribute> attributes, UUID modelId, UUID currentRecordId) {
        // Используем ту же валидацию, что и при создании
        validateRecordData(data, attributes, modelId);
    }

    private void checkUniquenessForUpdate(Map<String, Object> data, List<Attribute> attributes, UUID modelId, UUID currentRecordId) {
        for (Attribute attribute : attributes) {
            if (Boolean.TRUE.equals(attribute.getUniqueConstraint())) {
                Object value = data.get(attribute.getName());
                if (value != null) {
                    // Получаем все записи модели, исключая текущую
                    List<Record> existing = recordRepository.findByModelId(modelId);
                    for (Record record : existing) {
                        // Пропускаем текущую запись и удаленные
                        if (record.getId().equals(currentRecordId) || "deleted".equals(record.getStatus())) {
                            continue;
                        }
                        try {
                            Map<String, Object> recordData = objectMapper.readValue(record.getData(), Map.class);
                            Object existingValue = recordData.get(attribute.getName());
                            if (value.equals(existingValue)) {
                                throw new ValidationException(attribute.getName(),
                                        "Значение '" + value + "' уже существует");
                            }
                        } catch (ValidationException e) {
                            throw e; // Пробрасываем ValidationException дальше
                        } catch (Exception e) {
                            log.warn("Error checking uniqueness for record {}: {}", record.getId(), e.getMessage());
                        }
                    }
                }
            }
        }
    }

    private void validateRecordData(Map<String, Object> data, List<Attribute> attributes, UUID modelId) {
        Map<String, String> fieldErrors = new HashMap<>();

        // Валидация 1: Проверка обязательных атрибутов
        for (Attribute attribute : attributes) {
            if (Boolean.TRUE.equals(attribute.getRequired())) {
                Object value = data.get(attribute.getName());
                if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
                    fieldErrors.put(attribute.getName(), "Поле обязательно для заполнения");
                }
            }
        }

        // Валидация 2: Проверка типов данных и специфичных правил
        for (Attribute attribute : attributes) {
            Object value = data.get(attribute.getName());
            if (value != null) {
                String typeError = validateAttributeType(value, attribute);
                if (typeError != null) {
                    // Если для поля уже есть ошибка, объединяем сообщения
                    String existingError = fieldErrors.get(attribute.getName());
                    if (existingError != null) {
                        fieldErrors.put(attribute.getName(), existingError + "; " + typeError);
                    } else {
                        fieldErrors.put(attribute.getName(), typeError);
                    }
                } else {
                    // Валидация на основе validationRules (min, max, regex и т.д.)
                    String rulesError = validateAttributeRules(value, attribute);
                    if (rulesError != null) {
                        String existingError = fieldErrors.get(attribute.getName());
                        if (existingError != null) {
                            fieldErrors.put(attribute.getName(), existingError + "; " + rulesError);
                        } else {
                            fieldErrors.put(attribute.getName(), rulesError);
                        }
                    }
                }
            }
        }

        if (!fieldErrors.isEmpty()) {
            throw new ValidationException(fieldErrors);
        }
    }

    private String validateAttributeType(Object value, Attribute attribute) {
        return switch (attribute.getType()) {
            case STRING -> !(value instanceof String) ? "значение должно быть строкой" : null;
            case INTEGER -> {
                if (value instanceof String) {
                    try {
                        Long.parseLong((String) value);
                        yield null;
                    } catch (NumberFormatException e) {
                        yield "значение должно быть целым числом";
                    }
                }
                yield !(value instanceof Long) && !(value instanceof Integer) && !(value instanceof Number) ? "значение должно быть целым числом" : null;
            }
            case FLOAT -> !(value instanceof Number) ? "значение должно быть числом" : null;
            case BOOLEAN -> !(value instanceof Boolean) ? "значение должно быть логическим (true/false)" : null;
            case DATE -> !isValidDate(value) ? "значение должно быть датой (YYYY-MM-DD)" : null;
            case DATETIME -> !isValidDateTime(value) ? "значение должно быть датой и временем (ISO 8601)" : null;
            case REFERENCE -> validateReference(value, attribute.getReferenceModel());
            case REFERENCE_ARRAY -> validateReferenceArray(value, attribute.getReferenceModel());
            case ENUM -> validateEnumValue(value, attribute.getEnumValues());
            case COMPOSITE -> validateComposite(value, attribute.getCompositeSchema());
            default -> null;
        };
    }

    private String validateReference(Object value, Model referenceModel) {
        if (!(value instanceof String)) {
            return "значение должно быть строкой (UUID)";
        }
        try {
            UUID uuid = UUID.fromString((String) value);
            if (referenceModel != null) {
                boolean exists = recordRepository.findById(uuid)
                        .map(record -> record.getModel().getId().equals(referenceModel.getId()))
                        .orElse(false);
                if (!exists) {
                    return "reference запись с ID " + value + " не найдена";
                }
            }
        } catch (IllegalArgumentException e) {
            return "значение должно быть валидным UUID";
        }
        return null;
    }

    private String validateReferenceArray(Object value, Model referenceModel) {
        if (!(value instanceof List)) {
            return "значение должно быть массивом";
        }
        @SuppressWarnings("unchecked")
        List<Object> array = (List<Object>) value;
        for (Object item : array) {
            String error = validateReference(item, referenceModel);
            if (error != null) {
                return "элемент массива: " + error;
            }
        }
        return null;
    }

    private String validateEnumValue(Object value, String enumValuesJson) {
        if (enumValuesJson == null || enumValuesJson.trim().isEmpty()) {
            return null; // Нет значений для проверки
        }
        try {
            String[] enumValues = objectMapper.readValue(enumValuesJson, String[].class);
            String valueStr = value.toString();
            for (String enumValue : enumValues) {
                if (enumValue.equals(valueStr)) {
                    return null; // Значение найдено
                }
            }
            return "значение '" + value + "' не входит в список допустимых: " + Arrays.toString(enumValues);
        } catch (Exception e) {
            return "ошибка парсинга enum значений";
        }
    }

    private String validateComposite(Object value, String compositeSchemaJson) {
        if (compositeSchemaJson == null || compositeSchemaJson.trim().isEmpty()) {
            return null;
        }
        if (!(value instanceof Map)) {
            return "значение должно быть объектом";
        }
        // Упрощенная валидация - можно расширить
        return null;
    }

    private boolean isValidDate(Object value) {
        if (!(value instanceof String)) {
            return false;
        }
        String str = (String) value;
        return str.matches("\\d{4}-\\d{2}-\\d{2}");
    }

    private boolean isValidDateTime(Object value) {
        if (!(value instanceof String)) {
            return false;
        }
        String str = (String) value;
        // Упрощенная проверка ISO 8601
        return str.contains("T") && str.matches(".*\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*");
    }

    /**
     * Валидация на основе validationRules из атрибута.
     * Поддерживаемые правила:
     * - min: минимальное значение (для чисел) или длина (для строк)
     * - max: максимальное значение (для чисел) или длина (для строк)
     * - regex: регулярное выражение для строк
     * - pattern: алиас для regex
     */
    private String validateAttributeRules(Object value, Attribute attribute) {
        String validationRulesJson = attribute.getValidationRules();
        if (validationRulesJson == null || validationRulesJson.trim().isEmpty()) {
            return null;
        }

        try {
            Map<String, Object> rules = objectMapper.readValue(validationRulesJson, Map.class);
            if (rules == null || rules.isEmpty()) {
                return null;
            }

            Attribute.AttributeType type = attribute.getType();

            // Валидация min/max для чисел
            if (type == Attribute.AttributeType.INTEGER || type == Attribute.AttributeType.FLOAT) {
                Number numValue;
                if (value instanceof Number) {
                    numValue = ((Number) value).doubleValue();
                } else if (value instanceof String) {
                    try {
                        numValue = Double.parseDouble((String) value);
                    } catch (NumberFormatException e) {
                        return null; // Ошибка типа уже обработана в validateAttributeType
                    }
                } else {
                    return null;
                }

                if (rules.containsKey("min")) {
                    Object minObj = rules.get("min");
                    if (minObj instanceof Number) {
                        double min = ((Number) minObj).doubleValue();
                        if (numValue.doubleValue() < min) {
                            return "значение должно быть не менее " + min;
                        }
                    }
                }

                if (rules.containsKey("max")) {
                    Object maxObj = rules.get("max");
                    if (maxObj instanceof Number) {
                        double max = ((Number) maxObj).doubleValue();
                        if (numValue.doubleValue() > max) {
                            return "значение должно быть не более " + max;
                        }
                    }
                }
            }

            // Валидация min/max для строк (длина)
            if (type == Attribute.AttributeType.STRING && value instanceof String) {
                String strValue = (String) value;
                int length = strValue.length();

                if (rules.containsKey("min")) {
                    Object minObj = rules.get("min");
                    if (minObj instanceof Number) {
                        int min = ((Number) minObj).intValue();
                        if (length < min) {
                            return "длина должна быть не менее " + min + " символов";
                        }
                    }
                }

                if (rules.containsKey("max")) {
                    Object maxObj = rules.get("max");
                    if (maxObj instanceof Number) {
                        int max = ((Number) maxObj).intValue();
                        if (length > max) {
                            return "длина должна быть не более " + max + " символов";
                        }
                    }
                }

                // Валидация по регулярному выражению
                String regex = null;
                if (rules.containsKey("regex")) {
                    regex = String.valueOf(rules.get("regex"));
                } else if (rules.containsKey("pattern")) {
                    regex = String.valueOf(rules.get("pattern"));
                }

                if (regex != null && !regex.isEmpty()) {
                    try {
                        if (!strValue.matches(regex)) {
                            String message = rules.containsKey("regexMessage") 
                                    ? String.valueOf(rules.get("regexMessage"))
                                    : "значение не соответствует требуемому формату";
                            return message;
                        }
                    } catch (Exception e) {
                        log.warn("Invalid regex pattern in validationRules for attribute {}: {}", attribute.getName(), regex);
                    }
                }
            }

            return null;
        } catch (Exception e) {
            log.warn("Error parsing validationRules for attribute {}: {}", attribute.getName(), e.getMessage());
            return null;
        }
    }

    private Map<String, Object> normalizeRecordData(Map<String, Object> data, List<Attribute> attributes) {
        Map<String, Object> normalized = new HashMap<>();
        Map<String, Attribute> attributeMap = new HashMap<>();
        for (Attribute attr : attributes) {
            attributeMap.put(attr.getName(), attr);
        }

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            Attribute attribute = attributeMap.get(key);

            if (attribute != null && value != null) {
                // Нормализация строк
                if (attribute.getType() == Attribute.AttributeType.STRING && value instanceof String) {
                    normalized.put(key, ((String) value).trim());
                }
                // Нормализация чисел
                else if (attribute.getType() == Attribute.AttributeType.INTEGER && value instanceof Number) {
                    Number numValue = (Number) value;
                    // Используем Long для больших чисел, Integer для малых
                    long longValue = numValue.longValue();
                    if (longValue >= Integer.MIN_VALUE && longValue <= Integer.MAX_VALUE) {
                        normalized.put(key, (int) longValue);
                    } else {
                        normalized.put(key, longValue);
                    }
                } else if (attribute.getType() == Attribute.AttributeType.FLOAT && value instanceof Number) {
                    normalized.put(key, ((Number) value).doubleValue());
                }
                // Остальные типы без изменений
                else {
                    normalized.put(key, value);
                }
            } else if (value != null) {
                // Поле не в модели - сохраняем как есть (или можно игнорировать)
                normalized.put(key, value);
            }
        }

        return normalized;
    }

    private void checkUniqueness(Map<String, Object> data, List<Attribute> attributes, UUID modelId) {
        for (Attribute attribute : attributes) {
            if (Boolean.TRUE.equals(attribute.getUniqueConstraint())) {
                Object value = data.get(attribute.getName());
                if (value != null) {
                    // Упрощенная проверка - в реальности нужен более сложный запрос
                    List<Record> existing = recordRepository.findByModelId(modelId);
                    for (Record record : existing) {
                        // Пропускаем удаленные записи
                        if ("deleted".equals(record.getStatus())) {
                            continue;
                        }
                        try {
                            Map<String, Object> recordData = objectMapper.readValue(record.getData(), Map.class);
                            Object existingValue = recordData.get(attribute.getName());
                            if (value.equals(existingValue)) {
                                throw new ValidationException(attribute.getName(),
                                        "Значение '" + value + "' уже существует");
                            }
                        } catch (ValidationException e) {
                            throw e; // Пробрасываем ValidationException дальше
                        } catch (Exception e) {
                            log.warn("Error checking uniqueness for record {}: {}", record.getId(), e.getMessage());
                        }
                    }
                }
            }
        }
    }

    private String convertToJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new RuntimeException("Error converting data to JSON", e);
        }
    }

    // ========== Методы для версионирования ==========

    private void saveRecordVersion(Record record, UUID userId) {
        saveRecordVersion(record, new ArrayList<>(), userId);
    }

    private void saveRecordVersion(Record record, List<String> changedFields, UUID userId) {
        // Проверяем, существует ли уже версия с таким номером
        Optional<RecordVersion> existingVersion = recordVersionRepository.findByRecordIdAndVersion(
                record.getId(), record.getVersion());

        String changedFieldsJson;
        try {
            changedFieldsJson = objectMapper.writeValueAsString(changedFields);
        } catch (Exception e) {
            log.warn("Error serializing changedFields: {}", e.getMessage());
            changedFieldsJson = "[]";
        }

        RecordVersion version;
        if (existingVersion.isPresent()) {
            // Обновляем существующую версию (на случай, если данные изменились)
            version = existingVersion.get();
            version.setData(record.getData());
            version.setChangedFields(changedFieldsJson);
            // createdBy не меняем, так как это оригинальный автор версии
        } else {
            // Создаем новую версию
            version = RecordVersion.builder()
                    .record(record)
                    .version(record.getVersion())
                    .data(record.getData())
                    .changedFields(changedFieldsJson)
                    .createdBy(userId)
                    .build();
        }
        recordVersionRepository.save(version);
    }

    private List<String> getChangedFields(Map<String, Object> oldData, Map<String, Object> newData) {
        List<String> changed = new ArrayList<>();
        Set<String> allKeys = new HashSet<>();
        allKeys.addAll(oldData.keySet());
        allKeys.addAll(newData.keySet());

        for (String key : allKeys) {
            Object oldValue = oldData.get(key);
            Object newValue = newData.get(key);
            if (!Objects.equals(oldValue, newValue)) {
                changed.add(key);
            }
        }

        return changed;
    }

    @Transactional(readOnly = true)
    public RecordVersionsResponse getRecordVersions(UUID modelId, UUID recordId) {
        log.debug("Getting versions for record: model={}, id={}", modelId, recordId);

        // Проверка существования записи
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));

        if (!record.getModel().getId().equals(modelId)) {
            throw new ResourceNotFoundException("Запись с ID " + recordId + " не найдена в модели " + modelId);
        }

        // Получаем все версии
        List<RecordVersion> versions = recordVersionRepository.findByRecordIdOrderByVersionDesc(recordId);

        // Преобразуем в DTO
        List<RecordVersionResponse> versionResponses = versions.stream()
                .map(this::toRecordVersionResponse)
                .toList();

        return RecordVersionsResponse.builder()
                .recordId(recordId)
                .currentVersion(record.getVersion())
                .versions(versionResponses)
                .build();
    }

    @Transactional(readOnly = true)
    public RecordVersionResponse getRecordVersion(UUID modelId, UUID recordId, Integer version) {
        log.debug("Getting version {} for record: model={}, id={}", version, modelId, recordId);

        // Проверка существования записи
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));

        if (!record.getModel().getId().equals(modelId)) {
            throw new ResourceNotFoundException("Запись с ID " + recordId + " не найдена в модели " + modelId);
        }

        // Получаем версию
        RecordVersion recordVersion = recordVersionRepository.findByRecordIdAndVersion(recordId, version)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Версия " + version + " для записи " + recordId + " не найдена"));

        return toRecordVersionResponse(recordVersion);
    }

    @Transactional
    public RecordResponse restoreRecordVersion(UUID modelId, UUID recordId, Integer version, UUID userId) {
        log.debug("Restoring record {} to version {}: model={}", recordId, version, modelId);

        // Проверка существования записи
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));

        if (!record.getModel().getId().equals(modelId)) {
            throw new ResourceNotFoundException("Запись с ID " + recordId + " не найдена в модели " + modelId);
        }

        // Получаем версию для отката
        RecordVersion recordVersion = recordVersionRepository.findByRecordIdAndVersion(recordId, version)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Версия " + version + " для записи " + recordId + " не найдена"));

        // Сохраняем текущую версию перед откатом
        saveRecordVersion(record, userId);

        // Восстанавливаем данные из версии
        record.setData(recordVersion.getData());
        record.setVersion(record.getVersion() + 1);
        record.setUpdatedBy(userId);
        
        // Если запись была удалена, восстанавливаем её
        if ("deleted".equals(record.getStatus())) {
            record.setStatus("active");
        }

        // Сохраняем
        record = recordRepository.save(record);

        log.info("Record restored to version {}: model={}, id={}, newVersion={}", 
                version, modelId, recordId, record.getVersion());
        return RecordResponse.fromEntity(record, objectMapper);
    }

    private RecordVersionResponse toRecordVersionResponse(RecordVersion version) {
        try {
            JsonNode dataNode = objectMapper.readTree(version.getData());
            
            // Парсим changedFields из JSON строки
            List<String> changedFields = new ArrayList<>();
            if (version.getChangedFields() != null && !version.getChangedFields().trim().isEmpty()) {
                try {
                    changedFields = objectMapper.readValue(version.getChangedFields(), 
                            objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
                } catch (Exception e) {
                    log.warn("Error parsing changedFields for version {}: {}", version.getVersion(), e.getMessage());
                }
            }
            
            return RecordVersionResponse.builder()
                    .version(version.getVersion())
                    .data(dataNode)
                    .changedFields(changedFields)
                    .createdAt(version.getCreatedAt())
                    .createdBy(version.getCreatedBy())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error parsing version data", e);
        }
    }

    /**
     * Извлекает имя записи из данных для логирования
     * Ищет поля: name, title, название, наименование и т.д.
     */
    private String extractRecordName(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }

        // Приоритетные поля для имени
        String[] nameFields = {"name", "title", "название", "наименование", "имя"};
        for (String field : nameFields) {
            Object value = data.get(field);
            if (value != null) {
                return value.toString();
            }
        }

        // Если не найдено, берем первое строковое значение
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getValue() instanceof String && !entry.getValue().toString().trim().isEmpty()) {
                return entry.getValue().toString();
            }
        }

        return null;
    }
}
