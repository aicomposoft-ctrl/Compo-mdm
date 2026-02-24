package com.compo.mdm.service;

import com.compo.mdm.dto.DuplicateGroupResponse;
import com.compo.mdm.dto.DuplicateRecordResponse;
import com.compo.mdm.dto.MergeDuplicatesRequest;
import com.compo.mdm.dto.RecordResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DuplicateDetectionService {

    private final RecordRepository recordRepository;
    private final ModelRepository modelRepository;
    private final AttributeRepository attributeRepository;
    private final DuplicateGroupRepository duplicateGroupRepository;
    private final DuplicateRecordRepository duplicateRecordRepository;
    private final DuplicateMatchingRuleRepository matchingRuleRepository;
    private final RecordTaxonomyAssignmentRepository recordTaxonomyAssignmentRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    private static final float DEFAULT_SIMILARITY_THRESHOLD = 0.7f; // Порог схожести для определения дубликатов

    /**
     * Обнаружение дубликатов для всех записей модели
     */
    @Transactional
    public int detectDuplicates(UUID modelId) {
        log.info("Starting duplicate detection for model: {}", modelId);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new RuntimeException("Model not found: " + modelId));

        // Получаем все активные записи модели
        List<com.compo.mdm.entity.Record> records = recordRepository.findByModelId(modelId).stream()
                .filter(r -> !"deleted".equals(r.getStatus()))
                .collect(Collectors.toList());

        if (records.size() < 2) {
            log.info("Not enough records for duplicate detection: {}", records.size());
            return 0;
        }

        // Получаем правила сопоставления
        List<DuplicateMatchingRule> rules = matchingRuleRepository.findByModelIdAndIsActiveTrue(modelId);
        if (rules.isEmpty()) {
            log.warn("No matching rules found for model: {}. Using default rules.", modelId);
            rules = createDefaultRules(modelId);
        }

        // Находим дубликаты
        Map<com.compo.mdm.entity.Record, List<RecordSimilarity>> duplicateMap = findDuplicatePairs(records, rules);

        // Группируем дубликаты
        List<DuplicateGroup> groups = groupDuplicates(duplicateMap, model);

        // Сохраняем группы
        int groupsCreated = 0;
        for (DuplicateGroup group : groups) {
            if (group.getDuplicateRecords().size() >= 2) {
                duplicateGroupRepository.save(group);
                groupsCreated++;
            }
        }

        log.info("Duplicate detection completed. Created {} duplicate groups for model: {}", groupsCreated, modelId);
        return groupsCreated;
    }

    /**
     * Находит пары дубликатов
     */
    private Map<com.compo.mdm.entity.Record, List<RecordSimilarity>> findDuplicatePairs(
            List<com.compo.mdm.entity.Record> records,
            List<DuplicateMatchingRule> rules
    ) {
        Map<com.compo.mdm.entity.Record, List<RecordSimilarity>> duplicateMap = new HashMap<>();
        Set<String> processedPairs = new HashSet<>();

        for (int i = 0; i < records.size(); i++) {
            com.compo.mdm.entity.Record record1 = records.get(i);
            Map<String, Object> data1 = parseRecordData(record1);

            for (int j = i + 1; j < records.size(); j++) {
                com.compo.mdm.entity.Record record2 = records.get(j);
                Map<String, Object> data2 = parseRecordData(record2);

                // Проверяем, не обрабатывали ли мы уже эту пару
                String pairKey = createPairKey(record1.getId(), record2.getId());
                if (processedPairs.contains(pairKey)) {
                    continue;
                }
                processedPairs.add(pairKey);

                // Вычисляем схожесть
                float similarity = calculateSimilarity(data1, data2, rules);

                if (similarity >= DEFAULT_SIMILARITY_THRESHOLD) {
                    duplicateMap.computeIfAbsent(record1, k -> new ArrayList<>())
                            .add(new RecordSimilarity(record2, similarity));
                    duplicateMap.computeIfAbsent(record2, k -> new ArrayList<>())
                            .add(new RecordSimilarity(record1, similarity));
                }
            }
        }

        return duplicateMap;
    }

    /**
     * Вычисляет схожесть двух записей на основе правил
     */
    private float calculateSimilarity(
            Map<String, Object> data1,
            Map<String, Object> data2,
            List<DuplicateMatchingRule> rules
    ) {
        if (rules.isEmpty()) {
            return 0.0f;
        }

        float totalScore = 0.0f;
        float totalWeight = 0.0f;

        for (DuplicateMatchingRule rule : rules) {
            String attributeName = rule.getAttributeName();
            Object value1 = data1.get(attributeName);
            Object value2 = data2.get(attributeName);

            if (value1 == null || value2 == null) {
                continue;
            }

            float attributeSimilarity = calculateAttributeSimilarity(
                    value1, value2, rule.getAlgorithm(), rule.getThreshold()
            );

            if (attributeSimilarity >= rule.getThreshold()) {
                totalScore += attributeSimilarity * rule.getWeight();
                totalWeight += rule.getWeight();
            }
        }

        return totalWeight > 0 ? totalScore / totalWeight : 0.0f;
    }

    /**
     * Вычисляет схожесть значений атрибута
     */
    private float calculateAttributeSimilarity(
            Object value1,
            Object value2,
            DuplicateMatchingRule.Algorithm algorithm,
            float threshold
    ) {
        String str1 = value1.toString().trim().toLowerCase();
        String str2 = value2.toString().trim().toLowerCase();

        if (str1.isEmpty() || str2.isEmpty()) {
            return 0.0f;
        }

        switch (algorithm) {
            case EXACT:
                return str1.equals(str2) ? 1.0f : 0.0f;

            case CONTAINS:
                return (str1.contains(str2) || str2.contains(str1)) ? 1.0f : 0.0f;

            case LEVENSHTEIN:
                return calculateLevenshteinSimilarity(str1, str2);

            case JARO_WINKLER:
                return calculateJaroWinklerSimilarity(str1, str2);

            case FUZZY:
                // Используем Jaro-Winkler как fuzzy алгоритм
                return calculateJaroWinklerSimilarity(str1, str2);

            default:
                return str1.equals(str2) ? 1.0f : 0.0f;
        }
    }

    /**
     * Расстояние Левенштейна (нормализованное)
     */
    private float calculateLevenshteinSimilarity(String s1, String s2) {
        int maxLen = Math.max(s1.length(), s2.length());
        if (maxLen == 0) {
            return 1.0f;
        }

        int distance = levenshteinDistance(s1, s2);
        return 1.0f - ((float) distance / maxLen);
    }

    private int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }

        return dp[s1.length()][s2.length()];
    }

    /**
     * Jaro-Winkler схожесть
     */
    private float calculateJaroWinklerSimilarity(String s1, String s2) {
        float jaro = jaroSimilarity(s1, s2);
        int prefixLen = commonPrefixLength(s1, s2, 4);
        return jaro + (0.1f * prefixLen * (1 - jaro));
    }

    private float jaroSimilarity(String s1, String s2) {
        if (s1.equals(s2)) {
            return 1.0f;
        }

        int matchWindow = Math.max(s1.length(), s2.length()) / 2 - 1;
        boolean[] s1Matches = new boolean[s1.length()];
        boolean[] s2Matches = new boolean[s2.length()];

        int matches = 0;
        int transpositions = 0;

        // Находим совпадения
        for (int i = 0; i < s1.length(); i++) {
            int start = Math.max(0, i - matchWindow);
            int end = Math.min(i + matchWindow + 1, s2.length());

            for (int j = start; j < end; j++) {
                if (s2Matches[j] || s1.charAt(i) != s2.charAt(j)) {
                    continue;
                }
                s1Matches[i] = true;
                s2Matches[j] = true;
                matches++;
                break;
            }
        }

        if (matches == 0) {
            return 0.0f;
        }

        // Находим транспозиции
        int k = 0;
        for (int i = 0; i < s1.length(); i++) {
            if (!s1Matches[i]) {
                continue;
            }
            while (!s2Matches[k]) {
                k++;
            }
            if (s1.charAt(i) != s2.charAt(k)) {
                transpositions++;
            }
            k++;
        }

        return ((float) matches / s1.length() +
                (float) matches / s2.length() +
                (float) (matches - transpositions / 2.0) / matches) / 3.0f;
    }

    private int commonPrefixLength(String s1, String s2, int maxLen) {
        int len = Math.min(Math.min(s1.length(), s2.length()), maxLen);
        for (int i = 0; i < len; i++) {
            if (s1.charAt(i) != s2.charAt(i)) {
                return i;
            }
        }
        return len;
    }

    /**
     * Группирует дубликаты в группы
     */
    private List<DuplicateGroup> groupDuplicates(
            Map<com.compo.mdm.entity.Record, List<RecordSimilarity>> duplicateMap,
            Model model
    ) {
        List<DuplicateGroup> groups = new ArrayList<>();
        Set<UUID> processedRecords = new HashSet<>();

        for (Map.Entry<com.compo.mdm.entity.Record, List<RecordSimilarity>> entry : duplicateMap.entrySet()) {
            com.compo.mdm.entity.Record record = entry.getKey();
            if (processedRecords.contains(record.getId())) {
                continue;
            }

            // Собираем все связанные записи
            Set<com.compo.mdm.entity.Record> groupRecords = new HashSet<>();
            groupRecords.add(record);
            collectRelatedRecords(record, duplicateMap, groupRecords, processedRecords);

            if (groupRecords.size() >= 2) {
                // Создаем группу дубликатов
                DuplicateGroup group = DuplicateGroup.builder()
                        .model(model)
                        .status(DuplicateGroup.Status.PENDING)
                        .build();

                // Вычисляем среднюю схожесть
                float avgSimilarity = calculateAverageSimilarity(groupRecords, duplicateMap);
                group.setSimilarityScore(avgSimilarity);

                // Добавляем записи в группу
                for (com.compo.mdm.entity.Record rec : groupRecords) {
                    DuplicateRecord duplicateRecord = DuplicateRecord.builder()
                            .duplicateGroup(group)
                            .record(rec)
                            .isGolden(false)
                            .build();
                    group.getDuplicateRecords().add(duplicateRecord);
                }

                groups.add(group);
            }
        }

        return groups;
    }

    private void collectRelatedRecords(
            com.compo.mdm.entity.Record record,
            Map<com.compo.mdm.entity.Record, List<RecordSimilarity>> duplicateMap,
            Set<com.compo.mdm.entity.Record> groupRecords,
            Set<UUID> processedRecords
    ) {
        processedRecords.add(record.getId());
        List<RecordSimilarity> similarities = duplicateMap.get(record);
        if (similarities == null) {
            return;
        }

        for (RecordSimilarity sim : similarities) {
            if (!processedRecords.contains(sim.record.getId())) {
                groupRecords.add(sim.record);
                collectRelatedRecords(sim.record, duplicateMap, groupRecords, processedRecords);
            }
        }
    }

    private float calculateAverageSimilarity(
            Set<com.compo.mdm.entity.Record> records,
            Map<com.compo.mdm.entity.Record, List<RecordSimilarity>> duplicateMap
    ) {
        float totalSimilarity = 0.0f;
        int count = 0;

        for (com.compo.mdm.entity.Record record : records) {
            List<RecordSimilarity> similarities = duplicateMap.get(record);
            if (similarities != null) {
                for (RecordSimilarity sim : similarities) {
                    if (records.contains(sim.record)) {
                        totalSimilarity += sim.similarity;
                        count++;
                    }
                }
            }
        }

        return count > 0 ? totalSimilarity / count : 0.0f;
    }

    private String createPairKey(UUID id1, UUID id2) {
        return id1.compareTo(id2) < 0 ? id1 + "_" + id2 : id2 + "_" + id1;
    }

    private Map<String, Object> parseRecordData(com.compo.mdm.entity.Record record) {
        try {
            return objectMapper.readValue(record.getData(), Map.class);
        } catch (Exception e) {
            log.warn("Error parsing record data: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    private List<DuplicateMatchingRule> createDefaultRules(UUID modelId) {
        Model model = modelRepository.findById(modelId).orElse(null);
        if (model == null) {
            return Collections.emptyList();
        }

        List<Attribute> attributes = attributeRepository.findByModelId(modelId);
        List<DuplicateMatchingRule> rules = new ArrayList<>();

        // Создаем правила по умолчанию для строковых атрибутов
        for (Attribute attr : attributes) {
            if (attr.getType() == Attribute.AttributeType.STRING) {
                DuplicateMatchingRule rule = DuplicateMatchingRule.builder()
                        .model(model)
                        .attributeName(attr.getName())
                        .weight(0.5f) // Средний вес по умолчанию
                        .algorithm(DuplicateMatchingRule.Algorithm.JARO_WINKLER)
                        .threshold(0.8f)
                        .isActive(true)
                        .build();
                rules.add(rule);
            }
        }

        return rules;
    }

    /**
     * Получить список групп дубликатов для модели
     */
    @Transactional(readOnly = true)
    public Page<DuplicateGroupResponse> getDuplicateGroups(UUID modelId, DuplicateGroup.Status status, Pageable pageable) {
        Page<DuplicateGroup> groups;
        if (status != null) {
            groups = duplicateGroupRepository.findByModelIdAndStatusOrderByCreatedAtDesc(modelId, status, pageable);
        } else {
            groups = duplicateGroupRepository.findByModelIdOrderByCreatedAtDesc(modelId, pageable);
        }

        return groups.map(this::toGroupResponse);
    }

    /**
     * Получить группу дубликатов по ID
     */
    @Transactional(readOnly = true)
    public DuplicateGroupResponse getDuplicateGroupById(UUID groupId) {
        DuplicateGroup group = duplicateGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Duplicate group not found: " + groupId));
        return toGroupResponse(group);
    }

    private DuplicateGroupResponse toGroupResponse(DuplicateGroup group) {
        List<DuplicateRecordResponse> recordResponses = group.getDuplicateRecords().stream()
                .map(this::toRecordResponse)
                .collect(Collectors.toList());

        return DuplicateGroupResponse.builder()
                .id(group.getId())
                .modelId(group.getModel().getId())
                .modelName(group.getModel().getName())
                .status(group.getStatus())
                .similarityScore(group.getSimilarityScore())
                .createdAt(group.getCreatedAt())
                .updatedAt(group.getUpdatedAt())
                .reviewedBy(group.getReviewedBy())
                .reviewedAt(group.getReviewedAt())
                .records(recordResponses)
                .build();
    }

    private DuplicateRecordResponse toRecordResponse(DuplicateRecord duplicateRecord) {
        Map<String, Object> recordData = parseRecordData(duplicateRecord.getRecord());
        Map<String, Object> similarityDetails = null;

        if (duplicateRecord.getSimilarityDetails() != null) {
            try {
                similarityDetails = objectMapper.readValue(
                        duplicateRecord.getSimilarityDetails(),
                        new TypeReference<Map<String, Object>>() {}
                );
            } catch (Exception e) {
                log.warn("Error parsing similarity details: {}", e.getMessage());
            }
        }

        return DuplicateRecordResponse.builder()
                .id(duplicateRecord.getId())
                .recordId(duplicateRecord.getRecord().getId())
                .recordData(recordData)
                .isGolden(duplicateRecord.getIsGolden())
                .similarityDetails(similarityDetails)
                .createdAt(duplicateRecord.getCreatedAt())
                .build();
    }

    /**
     * Установить золотую запись в группе
     */
    @Transactional
    public void setGoldenRecord(UUID groupId, UUID recordId) {
        DuplicateGroup group = duplicateGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Duplicate group not found: " + groupId));

        // Сбрасываем все флаги isGolden
        for (DuplicateRecord dr : group.getDuplicateRecords()) {
            dr.setIsGolden(false);
        }

        // Устанавливаем новую золотую запись
        DuplicateRecord goldenRecord = group.getDuplicateRecords().stream()
                .filter(dr -> dr.getRecord().getId().equals(recordId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Record not found in group: " + recordId));

        goldenRecord.setIsGolden(true);
        duplicateRecordRepository.saveAll(group.getDuplicateRecords());
    }

    /**
     * Слияние дубликатов в золотую запись
     */
    @Transactional
    public RecordResponse mergeDuplicates(UUID groupId, MergeDuplicatesRequest request, UUID userId) {
        log.info("Merging duplicates in group: {}, golden record: {}", groupId, request.getGoldenRecordId());

        // Получаем группу
        DuplicateGroup group = duplicateGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Duplicate group not found: " + groupId));

        if (group.getStatus() == DuplicateGroup.Status.MERGED) {
            throw new RuntimeException("Group already merged");
        }

        // Получаем золотую запись
        com.compo.mdm.entity.Record goldenRecord = recordRepository.findById(request.getGoldenRecordId())
                .orElseThrow(() -> new RuntimeException("Golden record not found: " + request.getGoldenRecordId()));

        // Проверяем, что запись в группе
        boolean isInGroup = group.getDuplicateRecords().stream()
                .anyMatch(dr -> dr.getRecord().getId().equals(request.getGoldenRecordId()));
        if (!isInGroup) {
            throw new RuntimeException("Golden record is not in this duplicate group");
        }

        // Получаем все записи группы (кроме золотой)
        List<com.compo.mdm.entity.Record> duplicateRecords = group.getDuplicateRecords().stream()
                .map(DuplicateRecord::getRecord)
                .filter(r -> !r.getId().equals(request.getGoldenRecordId()))
                .collect(Collectors.toList());

        // Получаем текущие данные золотой записи
        Map<String, Object> goldenData = parseRecordData(goldenRecord);
        Map<String, Object> mergedData = new HashMap<>(goldenData);

        // Объединяем данные из дубликатов
        for (com.compo.mdm.entity.Record duplicate : duplicateRecords) {
            Map<String, Object> duplicateData = parseRecordData(duplicate);
            
            for (Map.Entry<String, Object> entry : duplicateData.entrySet()) {
                String field = entry.getKey();
                Object value = entry.getValue();
                
                // Если есть маппинг полей, используем его
                if (request.getFieldMapping() != null && request.getFieldMapping().containsKey(field)) {
                    UUID sourceRecordId = request.getFieldMapping().get(field);
                    if (duplicate.getId().equals(sourceRecordId)) {
                        mergedData.put(field, value);
                    }
                } else {
                    // Иначе используем значение из дубликата, если в золотой записи его нет или оно пустое
                    if (!mergedData.containsKey(field) || 
                        mergedData.get(field) == null || 
                        (mergedData.get(field) instanceof String && ((String) mergedData.get(field)).trim().isEmpty())) {
                        mergedData.put(field, value);
                    }
                }
            }
        }

        // Обновляем золотую запись
        String mergedDataJson = convertToJson(mergedData);
        goldenRecord.setData(mergedDataJson);
        goldenRecord.setVersion(goldenRecord.getVersion() + 1);
        goldenRecord.setUpdatedBy(userId);
        goldenRecord = recordRepository.save(goldenRecord);

        // Переносим связи таксономий на золотую запись
        for (com.compo.mdm.entity.Record duplicate : duplicateRecords) {
            List<RecordTaxonomyAssignment> assignments = recordTaxonomyAssignmentRepository.findByRecordId(duplicate.getId());
            for (RecordTaxonomyAssignment assignment : assignments) {
                // Проверяем, нет ли уже такой связи у золотой записи
                boolean exists = recordTaxonomyAssignmentRepository.findByRecordId(goldenRecord.getId()).stream()
                        .anyMatch(a -> a.getCategory().getId().equals(assignment.getCategory().getId()));
                
                if (!exists) {
                    RecordTaxonomyAssignment newAssignment = RecordTaxonomyAssignment.builder()
                            .record(goldenRecord)
                            .category(assignment.getCategory())
                            .createdBy(userId)
                            .build();
                    recordTaxonomyAssignmentRepository.save(newAssignment);
                }
            }
        }

        // Удаляем дубликаты (soft delete)
        if (Boolean.TRUE.equals(request.getDeleteDuplicates())) {
            for (com.compo.mdm.entity.Record duplicate : duplicateRecords) {
                duplicate.setStatus("deleted");
                duplicate.setUpdatedBy(userId);
                recordRepository.save(duplicate);
            }
        }

        // Обновляем статус группы
        group.setStatus(DuplicateGroup.Status.MERGED);
        group.setReviewedBy(userId);
        group.setReviewedAt(java.time.LocalDateTime.now());
        
        // Устанавливаем золотую запись
        for (DuplicateRecord dr : group.getDuplicateRecords()) {
            dr.setIsGolden(dr.getRecord().getId().equals(request.getGoldenRecordId()));
        }
        
        duplicateGroupRepository.save(group);

        // Логирование действия
        Map<String, Object> changes = new HashMap<>();
        changes.put("action", "merged");
        changes.put("duplicateCount", duplicateRecords.size());
        changes.put("mergedData", mergedData);
        auditLogService.logAction(
                AuditLog.ActionType.MERGE,
                AuditLog.EntityType.RECORD,
                goldenRecord.getId(),
                extractRecordName(mergedData),
                goldenRecord.getModel().getId(),
                changes
        );

        log.info("Duplicates merged successfully. Group: {}, Golden record: {}", groupId, request.getGoldenRecordId());
        
        return RecordResponse.fromEntity(goldenRecord, objectMapper);
    }

    private String extractRecordName(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }

        String[] nameFields = {"name", "title", "название", "наименование", "имя"};
        for (String field : nameFields) {
            Object value = data.get(field);
            if (value != null) {
                return value.toString();
            }
        }

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getValue() instanceof String && !entry.getValue().toString().trim().isEmpty()) {
                return entry.getValue().toString();
            }
        }

        return null;
    }

    private String convertToJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("Error converting data to JSON", e);
            throw new RuntimeException("Error converting data to JSON", e);
        }
    }

    /**
     * Вспомогательный класс для хранения схожести записей
     */
    private static class RecordSimilarity {
        final com.compo.mdm.entity.Record record;
        final float similarity;

        RecordSimilarity(com.compo.mdm.entity.Record record, float similarity) {
            this.record = record;
            this.similarity = similarity;
        }
    }
}
