package com.compo.mdm.service;

import com.compo.mdm.dto.CalculationResultResponse;
import com.compo.mdm.dto.CreateMetricRequest;
import com.compo.mdm.entity.DataQualityMetric;
import com.compo.mdm.entity.DataQualityScore;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Record;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.DataQualityMetricRepository;
import com.compo.mdm.repository.DataQualityScoreRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RecordRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DataQualityService {

    private final DataQualityMetricRepository metricRepository;
    private final DataQualityScoreRepository scoreRepository;
    private final ModelRepository modelRepository;
    private final RecordRepository recordRepository;
    private final DataStewardService dataStewardService;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    public DataQualityMetric createMetric(CreateMetricRequest request) {
        log.debug("Creating data quality metric: {}", request.getName());
        
        // Валидация входных данных
        if (request.getModelId() == null) {
            throw new ValidationException("Model ID is required");
        }
        
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Name is required");
        }
        
        if (request.getName().length() > 255) {
            throw new ValidationException("Name must not exceed 255 characters");
        }
        
        if (request.getType() == null) {
            throw new ValidationException("Type is required");
        }
        
        if (request.getWeight() == null) {
            throw new ValidationException("Weight is required");
        }
        
        if (request.getWeight().compareTo(BigDecimal.ZERO) < 0 || 
            request.getWeight().compareTo(BigDecimal.ONE) > 0) {
            throw new ValidationException("Weight must be between 0.0 and 1.0");
        }
        
        // Проверка существования модели
        Model model = modelRepository.findById(request.getModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + request.getModelId()));
        
        // Проверка уникальности имени метрики для модели
        if (metricRepository.findByModelIdAndName(request.getModelId(), request.getName()).isPresent()) {
            throw new ValidationException("Metric with this name already exists for this model");
        }
        
        // Проверка суммы весов метрик для модели
        BigDecimal totalWeight = metricRepository.getTotalWeightByModelId(request.getModelId());
        if (totalWeight == null) {
            totalWeight = BigDecimal.ZERO;
        }
        BigDecimal newTotalWeight = totalWeight.add(request.getWeight());
        if (newTotalWeight.compareTo(BigDecimal.ONE) > 0) {
            throw new ValidationException(
                    String.format("Total weight of metrics cannot exceed 1.0. Current total: %.2f", totalWeight));
        }
        
        // Валидация конфигурации в зависимости от типа метрики
        validateMetricConfig(request.getType(), request.getConfig());
        
        // Создание метрики
        String configJson;
        try {
            configJson = objectMapper.writeValueAsString(request.getConfig());
        } catch (Exception e) {
            log.error("Failed to serialize config to JSON", e);
            throw new ValidationException("Invalid config format: " + e.getMessage());
        }
        
        DataQualityMetric metric = DataQualityMetric.builder()
                .id(UUID.randomUUID())
                .model(model)
                .name(request.getName().trim())
                .type(request.getType())
                .weight(request.getWeight())
                .config(configJson)
                .isActive(true)
                .build();
        
        metric = metricRepository.save(metric);
        
        log.info("Data quality metric created: {} for model: {}", metric.getId(), request.getModelId());
        
        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", metric.getName());
        changes.put("type", metric.getType().toString());
        changes.put("weight", metric.getWeight());
        
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.DATA_QUALITY_METRIC,
                metric.getId(),
                "Data quality metric created: " + metric.getName(),
                request.getModelId(),
                changes
        );
        
        return metric;
    }
    
    private void validateMetricConfig(DataQualityMetric.Type type, Map<String, Object> config) {
        if (config == null) {
            throw new ValidationException("Config is required");
        }
        
        switch (type) {
            case COMPLETENESS:
                if (!config.containsKey("requiredFields") || 
                    !(config.get("requiredFields") instanceof java.util.List) ||
                    ((java.util.List<?>) config.get("requiredFields")).isEmpty()) {
                    throw new ValidationException("requiredFields must be specified for COMPLETENESS metric");
                }
                break;
            case ACCURACY:
                if (!config.containsKey("validationRules") || 
                    !(config.get("validationRules") instanceof Map)) {
                    throw new ValidationException("validationRules must be specified for ACCURACY metric");
                }
                break;
            case CONSISTENCY:
                if (!config.containsKey("businessRules") || 
                    !(config.get("businessRules") instanceof java.util.List)) {
                    throw new ValidationException("businessRules must be specified for CONSISTENCY metric");
                }
                break;
            case TIMELINESS:
                if (!config.containsKey("maxAgeDays") || 
                    !(config.get("maxAgeDays") instanceof Number)) {
                    throw new ValidationException("maxAgeDays must be specified for TIMELINESS metric");
                }
                break;
            case UNIQUENESS:
                if (!config.containsKey("uniqueFields") || 
                    !(config.get("uniqueFields") instanceof java.util.List) ||
                    ((java.util.List<?>) config.get("uniqueFields")).isEmpty()) {
                    throw new ValidationException("uniqueFields must be specified for UNIQUENESS metric");
                }
                break;
            case VALIDITY:
                if (!config.containsKey("typeConstraints") || 
                    !(config.get("typeConstraints") instanceof Map)) {
                    throw new ValidationException("typeConstraints must be specified for VALIDITY metric");
                }
                break;
        }
    }
    
    @Transactional(readOnly = true)
    public List<DataQualityMetric> getMetricsByModelId(UUID modelId) {
        log.debug("Getting metrics for model: {}", modelId);
        return metricRepository.findByModelIdAndIsActiveTrue(modelId);
    }
    
    @Transactional(readOnly = true)
    public java.util.Optional<DataQualityScore> getScoreByRecordId(UUID recordId) {
        log.debug("Getting quality score for record: {}", recordId);
        return scoreRepository.findByRecordId(recordId);
    }
    
    @Transactional(readOnly = true)
    public com.compo.mdm.dto.QualityReportResponse getQualityReport(
            UUID modelId, 
            java.time.LocalDate dateFrom, 
            java.time.LocalDate dateTo) {
        log.debug("Getting quality report for model: {}", modelId);
        
        // Получение всех оценок для модели
        List<DataQualityScore> scores;
        if (dateFrom != null && dateTo != null) {
            java.time.LocalDateTime from = dateFrom.atStartOfDay();
            java.time.LocalDateTime to = dateTo.atTime(23, 59, 59);
            scores = scoreRepository.findByModelIdAndCalculatedAtBetween(modelId, from, to);
        } else {
            scores = scoreRepository.findByModelId(modelId);
        }
        
        if (scores == null || scores.isEmpty()) {
            return createEmptyReport(modelId);
        }
        
        long totalRecords = scores.size();
        BigDecimal totalScore = BigDecimal.ZERO;
        
        // Распределение по диапазонам
        long range90_100 = 0;
        long range80_89 = 0;
        long range70_79 = 0;
        long range0_69 = 0;
        
        for (DataQualityScore score : scores) {
            BigDecimal overallScore = score.getOverallScore();
            totalScore = totalScore.add(overallScore);
            
            if (overallScore.compareTo(new BigDecimal("90.0")) >= 0) {
                range90_100++;
            } else if (overallScore.compareTo(new BigDecimal("80.0")) >= 0) {
                range80_89++;
            } else if (overallScore.compareTo(new BigDecimal("70.0")) >= 0) {
                range70_79++;
            } else {
                range0_69++;
            }
        }
        
        BigDecimal averageScore = totalScore.divide(new BigDecimal(totalRecords), 2, RoundingMode.HALF_UP);
        
        // Определение топ проблем
        List<com.compo.mdm.dto.QualityIssueResponse> topIssues = identifyTopIssues(modelId, scores);
        
        // Расчет трендов (упрощенная версия)
        List<com.compo.mdm.dto.QualityTrendResponse> trends = new java.util.ArrayList<>();
        
        return com.compo.mdm.dto.QualityReportResponse.builder()
                .modelId(modelId)
                .averageScore(averageScore)
                .totalRecords(totalRecords)
                .recordsByScoreRange(Map.of(
                        "90-100", range90_100,
                        "80-89", range80_89,
                        "70-79", range70_79,
                        "0-69", range0_69
                ))
                .topIssues(topIssues)
                .trends(trends)
                .build();
    }
    
    private com.compo.mdm.dto.QualityReportResponse createEmptyReport(UUID modelId) {
        return com.compo.mdm.dto.QualityReportResponse.builder()
                .modelId(modelId)
                .averageScore(BigDecimal.ZERO)
                .totalRecords(0L)
                .recordsByScoreRange(Map.of(
                        "90-100", 0L,
                        "80-89", 0L,
                        "70-79", 0L,
                        "0-69", 0L
                ))
                .topIssues(new java.util.ArrayList<>())
                .trends(new java.util.ArrayList<>())
                .build();
    }
    
    private List<com.compo.mdm.dto.QualityIssueResponse> identifyTopIssues(
            UUID modelId, List<DataQualityScore> scores) {
        // Получение всех метрик модели
        List<DataQualityMetric> metrics = metricRepository.findByModelIdAndIsActiveTrue(modelId);
        
        List<com.compo.mdm.dto.QualityIssueResponse> issues = new java.util.ArrayList<>();
        
        for (DataQualityMetric metric : metrics) {
            BigDecimal totalScoreForMetric = BigDecimal.ZERO;
            long recordsWithMetric = 0;
            
            for (DataQualityScore score : scores) {
                try {
                    Map<UUID, BigDecimal> metricScores = objectMapper.readValue(
                            score.getMetricScores(), 
                            new TypeReference<Map<UUID, BigDecimal>>() {});
                    
                    if (metricScores.containsKey(metric.getId())) {
                        BigDecimal metricScore = metricScores.get(metric.getId());
                        totalScoreForMetric = totalScoreForMetric.add(metricScore);
                        recordsWithMetric++;
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse metric scores", e);
                }
            }
            
            if (recordsWithMetric > 0) {
                BigDecimal averageMetricScore = totalScoreForMetric
                        .divide(new BigDecimal(recordsWithMetric), 2, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100.0"));
                
                // Если средняя оценка метрики < 70, это проблема
                if (averageMetricScore.compareTo(new BigDecimal("70.0")) < 0) {
                    issues.add(com.compo.mdm.dto.QualityIssueResponse.builder()
                            .metricId(metric.getId())
                            .metricName(metric.getName())
                            .affectedRecords(recordsWithMetric)
                            .averageScore(averageMetricScore)
                            .build());
                }
            }
        }
        
        // Сортировка по количеству затронутых записей
        issues.sort((a, b) -> Long.compare(b.getAffectedRecords(), a.getAffectedRecords()));
        
        // Топ 10 проблем
        return issues.stream().limit(10).collect(Collectors.toList());
    }
    
    public DataQualityScore calculateQualityScore(UUID recordId, UUID modelId) {
        log.debug("Calculating quality score for record: {}, model: {}", recordId, modelId);
        
        // Получение записи
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        
        // Получение активных метрик для модели
        List<DataQualityMetric> metrics = metricRepository.findByModelIdAndIsActiveTrue(modelId);
        
        if (metrics == null || metrics.isEmpty()) {
            log.warn("No active metrics found for model: {}", modelId);
            return createEmptyScore(recordId, modelId);
        }
        
        Map<UUID, BigDecimal> metricScores = new HashMap<>();
        BigDecimal weightedSum = BigDecimal.ZERO;
        
        // Расчет оценки для каждой метрики
        for (DataQualityMetric metric : metrics) {
            BigDecimal score = BigDecimal.ZERO;
            
            try {
                switch (metric.getType()) {
                    case COMPLETENESS:
                        score = calculateCompleteness(record, metric);
                        break;
                    case ACCURACY:
                        score = calculateAccuracy(record, metric);
                        break;
                    case CONSISTENCY:
                        score = calculateConsistency(record, metric);
                        break;
                    case TIMELINESS:
                        score = calculateTimeliness(record, metric);
                        break;
                    case UNIQUENESS:
                        score = calculateUniqueness(record, metric);
                        break;
                    case VALIDITY:
                        score = calculateValidity(record, metric);
                        break;
                }
            } catch (Exception e) {
                log.warn("Failed to calculate score for metric {}: {}", metric.getId(), e.getMessage());
                score = BigDecimal.ZERO;
            }
            
            metricScores.put(metric.getId(), score);
            weightedSum = weightedSum.add(score.multiply(metric.getWeight()));
        }
        
        // Общая оценка в процентах (0-100)
        BigDecimal overallScore = weightedSum.multiply(new BigDecimal("100.0"))
                .setScale(2, RoundingMode.HALF_UP);
        
        // Сохранение или обновление оценки
        DataQualityScore qualityScore = scoreRepository.findByRecordId(recordId).orElse(null);
        
        String metricScoresJson;
        try {
            metricScoresJson = objectMapper.writeValueAsString(metricScores);
        } catch (Exception e) {
            log.error("Failed to serialize metric scores to JSON", e);
            metricScoresJson = "{}";
        }
        
        if (qualityScore != null) {
            qualityScore.setOverallScore(overallScore);
            qualityScore.setMetricScores(metricScoresJson);
            qualityScore.setCalculatedAt(LocalDateTime.now());
            qualityScore = scoreRepository.save(qualityScore);
        } else {
            Model model = modelRepository.findById(modelId)
                    .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + modelId));
            
            qualityScore = DataQualityScore.builder()
                    .id(UUID.randomUUID())
                    .record(record)
                    .model(model)
                    .overallScore(overallScore)
                    .metricScores(metricScoresJson)
                    .build();
            qualityScore = scoreRepository.save(qualityScore);
        }
        
        // Проверка порога качества и отправка уведомлений
        if (overallScore.compareTo(new BigDecimal("70.0")) < 0) {
            log.debug("Low quality detected for record {}: {}", recordId, overallScore);
            try {
                dataStewardService.notifyAboutLowQuality(modelId, recordId, overallScore);
            } catch (Exception e) {
                log.warn("Failed to notify Data Stewards about low quality", e);
            }
        }
        
        return qualityScore;
    }
    
    private DataQualityScore createEmptyScore(UUID recordId, UUID modelId) {
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + modelId));
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        
        DataQualityScore qualityScore = DataQualityScore.builder()
                .id(UUID.randomUUID())
                .record(record)
                .model(model)
                .overallScore(BigDecimal.ZERO)
                .metricScores("{}")
                .build();
        return scoreRepository.save(qualityScore);
    }
    
    private BigDecimal calculateCompleteness(Record record, DataQualityMetric metric) {
        try {
            Map<String, Object> config = objectMapper.readValue(metric.getConfig(), 
                    new TypeReference<Map<String, Object>>() {});
            
            @SuppressWarnings("unchecked")
            List<String> requiredFields = (List<String>) config.get("requiredFields");
            
            if (requiredFields == null || requiredFields.isEmpty()) {
                return BigDecimal.ZERO;
            }
            
            Map<String, Object> recordData = objectMapper.readValue(record.getData(), 
                    new TypeReference<Map<String, Object>>() {});
            
            int totalFields = requiredFields.size();
            int filledFields = 0;
            
            for (String field : requiredFields) {
                Object value = recordData.get(field);
                if (value != null && !value.toString().trim().isEmpty()) {
                    filledFields++;
                }
            }
            
            if (totalFields == 0) {
                return BigDecimal.ZERO;
            }
            
            return new BigDecimal(filledFields)
                    .divide(new BigDecimal(totalFields), 4, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.error("Failed to calculate completeness", e);
            return BigDecimal.ZERO;
        }
    }
    
    private BigDecimal calculateAccuracy(Record record, DataQualityMetric metric) {
        try {
            Map<String, Object> config = objectMapper.readValue(metric.getConfig(), 
                    new TypeReference<Map<String, Object>>() {});
            
            @SuppressWarnings("unchecked")
            Map<String, String> validationRules = (Map<String, String>) config.get("validationRules");
            
            if (validationRules == null || validationRules.isEmpty()) {
                return BigDecimal.ZERO;
            }
            
            Map<String, Object> recordData = objectMapper.readValue(record.getData(), 
                    new TypeReference<Map<String, Object>>() {});
            
            int totalRules = validationRules.size();
            int validFields = 0;
            
            for (Map.Entry<String, String> entry : validationRules.entrySet()) {
                String field = entry.getKey();
                String pattern = entry.getValue();
                
                Object value = recordData.get(field);
                if (value != null) {
                    try {
                        Pattern regex = Pattern.compile(pattern);
                        if (regex.matcher(value.toString()).matches()) {
                            validFields++;
                        }
                    } catch (Exception e) {
                        log.warn("Invalid regex pattern for field {}: {}", field, pattern);
                    }
                }
            }
            
            if (totalRules == 0) {
                return BigDecimal.ZERO;
            }
            
            return new BigDecimal(validFields)
                    .divide(new BigDecimal(totalRules), 4, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.error("Failed to calculate accuracy", e);
            return BigDecimal.ZERO;
        }
    }
    
    private BigDecimal calculateConsistency(Record record, DataQualityMetric metric) {
        try {
            Map<String, Object> config = objectMapper.readValue(metric.getConfig(), 
                    new TypeReference<Map<String, Object>>() {});
            
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> businessRules = (List<Map<String, Object>>) config.get("businessRules");
            
            if (businessRules == null || businessRules.isEmpty()) {
                return BigDecimal.ZERO;
            }
            
            Map<String, Object> recordData = objectMapper.readValue(record.getData(), 
                    new TypeReference<Map<String, Object>>() {});
            
            int totalRules = businessRules.size();
            int satisfiedRules = 0;
            
            for (Map<String, Object> rule : businessRules) {
                if (evaluateBusinessRule(recordData, rule)) {
                    satisfiedRules++;
                }
            }
            
            if (totalRules == 0) {
                return BigDecimal.ZERO;
            }
            
            return new BigDecimal(satisfiedRules)
                    .divide(new BigDecimal(totalRules), 4, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.error("Failed to calculate consistency", e);
            return BigDecimal.ZERO;
        }
    }
    
    private boolean evaluateBusinessRule(Map<String, Object> data, Map<String, Object> rule) {
        String type = (String) rule.get("type");
        if (type == null) {
            return false;
        }
        
        switch (type) {
            case "DEPENDENCY":
                String fieldA = (String) rule.get("fieldA");
                String fieldB = (String) rule.get("fieldB");
                if (fieldA == null || fieldB == null) {
                    return false;
                }
                Object valueA = data.get(fieldA);
                if (valueA != null && !valueA.toString().trim().isEmpty()) {
                    Object valueB = data.get(fieldB);
                    return valueB != null && !valueB.toString().trim().isEmpty();
                }
                return true;
                
            case "RANGE":
                String field = (String) rule.get("field");
                if (field == null) {
                    return false;
                }
                Object value = data.get(field);
                if (value == null) {
                    return false;
                }
                try {
                    BigDecimal numericValue = new BigDecimal(value.toString());
                    @SuppressWarnings("unchecked")
                    Number minValue = (Number) rule.get("minValue");
                    @SuppressWarnings("unchecked")
                    Number maxValue = (Number) rule.get("maxValue");
                    if (minValue != null && numericValue.compareTo(new BigDecimal(minValue.toString())) < 0) {
                        return false;
                    }
                    if (maxValue != null && numericValue.compareTo(new BigDecimal(maxValue.toString())) > 0) {
                        return false;
                    }
                    return true;
                } catch (Exception e) {
                    return false;
                }
                
            case "ENUM":
                String enumField = (String) rule.get("field");
                if (enumField == null) {
                    return false;
                }
                Object enumValue = data.get(enumField);
                if (enumValue == null) {
                    return false;
                }
                @SuppressWarnings("unchecked")
                List<String> allowedValues = (List<String>) rule.get("allowedValues");
                if (allowedValues == null) {
                    return false;
                }
                return allowedValues.contains(enumValue.toString());
                
            case "CHRONOLOGICAL":
                String dateFieldA = (String) rule.get("fieldA");
                String dateFieldB = (String) rule.get("fieldB");
                if (dateFieldA == null || dateFieldB == null) {
                    return false;
                }
                Object dateA = data.get(dateFieldA);
                Object dateB = data.get(dateFieldB);
                if (dateA == null || dateB == null) {
                    return false;
                }
                try {
                    LocalDate dateAValue = LocalDate.parse(dateA.toString());
                    LocalDate dateBValue = LocalDate.parse(dateB.toString());
                    return dateAValue.isBefore(dateBValue) || dateAValue.isEqual(dateBValue);
                } catch (Exception e) {
                    return false;
                }
                
            default:
                return false;
        }
    }
    
    private BigDecimal calculateTimeliness(Record record, DataQualityMetric metric) {
        try {
            Map<String, Object> config = objectMapper.readValue(metric.getConfig(), 
                    new TypeReference<Map<String, Object>>() {});
            
            Number maxAgeDaysObj = (Number) config.get("maxAgeDays");
            if (maxAgeDaysObj == null || maxAgeDaysObj.intValue() <= 0) {
                return BigDecimal.ZERO;
            }
            int maxAgeDays = maxAgeDaysObj.intValue();
            
            String lastUpdateField = (String) config.get("lastUpdateField");
            if (lastUpdateField == null) {
                lastUpdateField = "updated_at";
            }
            
            Map<String, Object> recordData = objectMapper.readValue(record.getData(), 
                    new TypeReference<Map<String, Object>>() {});
            
            LocalDateTime lastUpdateDate = null;
            
            // Попытка получить дату из поля записи
            if (recordData.containsKey(lastUpdateField)) {
                try {
                    Object dateValue = recordData.get(lastUpdateField);
                    if (dateValue != null) {
                        lastUpdateDate = LocalDateTime.parse(dateValue.toString());
                    }
                } catch (Exception e) {
                    // Игнорируем ошибку парсинга
                }
            }
            
            // Если не найдено, используем updatedAt записи
            if (lastUpdateDate == null && record.getUpdatedAt() != null) {
                lastUpdateDate = record.getUpdatedAt();
            }
            
            if (lastUpdateDate == null) {
                return BigDecimal.ZERO;
            }
            
            long daysSinceUpdate = ChronoUnit.DAYS.between(lastUpdateDate, LocalDateTime.now());
            
            if (daysSinceUpdate <= 0) {
                return BigDecimal.ONE;
            } else if (daysSinceUpdate >= maxAgeDays) {
                return BigDecimal.ZERO;
            } else {
                // Линейная деградация
                BigDecimal score = BigDecimal.ONE.subtract(
                        new BigDecimal(daysSinceUpdate)
                                .divide(new BigDecimal(maxAgeDays), 4, RoundingMode.HALF_UP)
                );
                return score.max(BigDecimal.ZERO);
            }
        } catch (Exception e) {
            log.error("Failed to calculate timeliness", e);
            return BigDecimal.ZERO;
        }
    }
    
    private BigDecimal calculateUniqueness(Record record, DataQualityMetric metric) {
        try {
            Map<String, Object> config = objectMapper.readValue(metric.getConfig(), 
                    new TypeReference<Map<String, Object>>() {});
            
            @SuppressWarnings("unchecked")
            List<String> uniqueFields = (List<String>) config.get("uniqueFields");
            
            if (uniqueFields == null || uniqueFields.isEmpty()) {
                return BigDecimal.ZERO;
            }
            
            Map<String, Object> recordData = objectMapper.readValue(record.getData(), 
                    new TypeReference<Map<String, Object>>() {});
            
            int totalFields = uniqueFields.size();
            int uniqueFieldsCount = 0;
            
            for (String field : uniqueFields) {
                Object value = recordData.get(field);
                if (value != null && !value.toString().trim().isEmpty()) {
                    // Поиск других записей с таким же значением
                    // Используем упрощенную проверку через поиск всех записей модели
                    List<Record> allRecords = recordRepository.findByModelId(record.getModel().getId());
                    boolean isUnique = true;
                    
                    for (Record otherRecord : allRecords) {
                        if (otherRecord.getId().equals(record.getId())) {
                            continue;
                        }
                        try {
                            Map<String, Object> otherData = objectMapper.readValue(otherRecord.getData(), 
                                    new TypeReference<Map<String, Object>>() {});
                            Object otherValue = otherData.get(field);
                            if (otherValue != null && otherValue.toString().equals(value.toString())) {
                                isUnique = false;
                                break;
                            }
                        } catch (Exception e) {
                            // Игнорируем ошибки парсинга
                        }
                    }
                    
                    if (isUnique) {
                        uniqueFieldsCount++;
                    }
                }
            }
            
            if (totalFields == 0) {
                return BigDecimal.ZERO;
            }
            
            return new BigDecimal(uniqueFieldsCount)
                    .divide(new BigDecimal(totalFields), 4, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.error("Failed to calculate uniqueness", e);
            return BigDecimal.ZERO;
        }
    }
    
    private BigDecimal calculateValidity(Record record, DataQualityMetric metric) {
        // VALIDITY похож на ACCURACY, но проверяет типы данных
        // Упрощенная реализация
        return calculateAccuracy(record, metric);
    }
    
    public CalculationResultResponse calculateQualityScoresForModel(UUID modelId, int batchSize) {
        log.debug("Calculating quality scores for model: {} with batch size: {}", modelId, batchSize);
        
        // Получение всех записей модели
        List<Record> records = recordRepository.findByModelId(modelId);
        long totalRecords = records.size();
        int calculatedCount = 0;
        List<String> errors = new ArrayList<>();
        
        // Обработка батчами для оптимизации
        for (int i = 0; i < records.size(); i += batchSize) {
            int endIndex = Math.min(i + batchSize, records.size());
            List<Record> batch = records.subList(i, endIndex);
            
            for (Record record : batch) {
                try {
                    calculateQualityScore(record.getId(), modelId);
                    calculatedCount++;
                } catch (Exception e) {
                    String error = String.format("Error calculating score for record %s: %s", 
                            record.getId(), e.getMessage());
                    errors.add(error);
                    log.warn(error, e);
                }
            }
        }
        
        log.info("Calculated quality scores for {}/{} records in model {}", 
                calculatedCount, totalRecords, modelId);
        
        return CalculationResultResponse.builder()
                .totalRecords(totalRecords)
                .calculatedCount(calculatedCount)
                .errors(errors)
                .message(String.format("Calculated %d out of %d records", calculatedCount, totalRecords))
                .build();
    }
    
}
