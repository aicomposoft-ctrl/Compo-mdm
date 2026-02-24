package com.compo.mdm.service;

import com.compo.mdm.dto.RecordResponse;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Record;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecordImportExportService {

    private final RecordRepository recordRepository;
    private final ModelRepository modelRepository;
    private final AttributeRepository attributeRepository;
    private final RecordService recordService;
    private final ObjectMapper objectMapper;

    /**
     * Экспорт записей в CSV формат
     */
    @Transactional(readOnly = true)
    public byte[] exportToCsv(UUID modelId) throws IOException {
        log.debug("Exporting records to CSV for model: {}", modelId);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        List<Attribute> attributes = attributeRepository.findByModelId(modelId);
        List<Record> records = recordRepository.findByModelId(modelId);

        // Создаем CSV с заголовками
        StringWriter writer = new StringWriter();
        CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT);

        // Заголовки: ID, статус, версия, атрибуты модели
        List<String> headers = new ArrayList<>();
        headers.add("ID");
        headers.add("Статус");
        headers.add("Версия");
        headers.add("Создан");
        headers.add("Обновлен");
        attributes.forEach(attr -> headers.add(attr.getName()));
        csvPrinter.printRecord(headers);

        // Данные записей
        for (Record record : records) {
            try {
                Map<String, Object> data = objectMapper.readValue(record.getData(), Map.class);
                List<String> row = new ArrayList<>();
                row.add(record.getId().toString());
                row.add(record.getStatus());
                row.add(record.getVersion().toString());
                row.add(record.getCreatedAt() != null ? record.getCreatedAt().toString() : "");
                row.add(record.getUpdatedAt() != null ? record.getUpdatedAt().toString() : "");

                // Значения атрибутов
                for (Attribute attr : attributes) {
                    Object value = data.get(attr.getName());
                    if (value == null) {
                        row.add("");
                    } else if (value instanceof List || value instanceof Map) {
                        // Для массивов и объектов - JSON строка
                        row.add(objectMapper.writeValueAsString(value));
                    } else {
                        row.add(value.toString());
                    }
                }
                csvPrinter.printRecord(row);
            } catch (Exception e) {
                log.warn("Error processing record {} for CSV export: {}", record.getId(), e.getMessage());
            }
        }

        csvPrinter.flush();
        csvPrinter.close();
        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Экспорт записей в JSON формат
     */
    @Transactional(readOnly = true)
    public byte[] exportToJson(UUID modelId) throws IOException {
        log.debug("Exporting records to JSON for model: {}", modelId);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        List<Record> records = recordRepository.findByModelId(modelId);
        List<RecordResponse> recordResponses = records.stream()
                .map(record -> RecordResponse.fromEntity(record, objectMapper))
                .collect(Collectors.toList());

        Map<String, Object> exportData = new HashMap<>();
        exportData.put("modelId", modelId.toString());
        exportData.put("modelName", model.getName());
        exportData.put("exportDate", new Date().toString());
        exportData.put("totalRecords", recordResponses.size());
        exportData.put("records", recordResponses);

        return objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsBytes(exportData);
    }

    /**
     * Импорт записей из CSV файла
     */
    @Transactional
    public ImportResult importFromCsv(UUID modelId, MultipartFile file, UUID userId) throws IOException {
        log.debug("Importing records from CSV for model: {}", modelId);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        List<Attribute> attributes = attributeRepository.findByModelId(modelId);
        Map<String, Attribute> attributeMap = attributes.stream()
                .collect(Collectors.toMap(Attribute::getName, attr -> attr));

        // Парсим CSV
        InputStream inputStream = file.getInputStream();
        Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
        CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT.withFirstRecordAsHeader());

        int successCount = 0;
        int errorCount = 0;
        List<String> errors = new ArrayList<>();

        try {
            Map<String, Integer> headerMap = csvParser.getHeaderMap();
            List<String> headers = new ArrayList<>(headerMap.keySet());

            // Раньше требовались строгие служебные колонки ID и Статус.
            // Для удобства импорта новых записей делаем их необязательными:
            // если их нет, просто создаём новые записи с автоматическими ID и статусом по умолчанию.
            boolean hasIdColumn = headers.contains("ID");
            boolean hasStatusColumn = headers.contains("Статус");
            if (!hasIdColumn || !hasStatusColumn) {
                log.warn("CSV import without service columns ID/Статус. New records will be created with generated IDs and default status.");
            }

            for (CSVRecord csvRecord : csvParser) {
                try {
                    Map<String, Object> recordData = new HashMap<>();

                    // Парсим данные из CSV строки
                    for (String header : headers) {
                        if (header.equals("ID") || header.equals("Статус") || header.equals("Версия") ||
                            header.equals("Создан") || header.equals("Обновлен")) {
                            continue; // Пропускаем служебные поля
                        }

                        String value = csvRecord.get(header);
                        if (value != null && !value.trim().isEmpty()) {
                            Attribute attr = attributeMap.get(header);
                            if (attr != null) {
                                // Парсим значение в зависимости от типа атрибута
                                Object parsedValue = parseValue(value, attr);
                                recordData.put(header, parsedValue);
                            }
                        }
                    }

                    // Создаем запись через RecordService (с валидацией)
                    com.compo.mdm.dto.CreateRecordRequest createRequest = new com.compo.mdm.dto.CreateRecordRequest();
                    createRequest.setData(recordData);
                    recordService.createRecord(modelId, createRequest, userId);
                    successCount++;
                } catch (Exception e) {
                    errorCount++;
                    String error = String.format("Строка %d: %s", csvRecord.getRecordNumber(), e.getMessage());
                    errors.add(error);
                    log.warn("Error importing CSV record at line {}: {}", csvRecord.getRecordNumber(), e.getMessage());
                }
            }
        } finally {
            csvParser.close();
            reader.close();
        }

        return ImportResult.builder()
                .successCount(successCount)
                .errorCount(errorCount)
                .errors(errors)
                .build();
    }

    /**
     * Импорт записей из JSON файла
     */
    @Transactional
    public ImportResult importFromJson(UUID modelId, MultipartFile file, UUID userId) throws IOException {
        log.debug("Importing records from JSON for model: {}", modelId);

        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        String jsonContent = new String(file.getBytes(), StandardCharsets.UTF_8);
        Map<String, Object> importData = objectMapper.readValue(jsonContent, Map.class);

        List<Map<String, Object>> recordsData;
        if (importData.containsKey("records")) {
            recordsData = (List<Map<String, Object>>) importData.get("records");
        } else if (importData.containsKey("data")) {
            recordsData = (List<Map<String, Object>>) importData.get("data");
        } else {
            // Если это массив записей напрямую
            recordsData = objectMapper.readValue(jsonContent, List.class);
        }

        int successCount = 0;
        int errorCount = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < recordsData.size(); i++) {
            try {
                Map<String, Object> recordData = recordsData.get(i);
                
                // Извлекаем data из RecordResponse, если это полный объект
                if (recordData.containsKey("data")) {
                    recordData = (Map<String, Object>) recordData.get("data");
                }

                com.compo.mdm.dto.CreateRecordRequest createRequest = new com.compo.mdm.dto.CreateRecordRequest();
                createRequest.setData(recordData);
                recordService.createRecord(modelId, createRequest, userId);
                successCount++;
            } catch (Exception e) {
                errorCount++;
                String error = String.format("Запись %d: %s", i + 1, e.getMessage());
                errors.add(error);
                log.warn("Error importing JSON record at index {}: {}", i, e.getMessage());
            }
        }

        return ImportResult.builder()
                .successCount(successCount)
                .errorCount(errorCount)
                .errors(errors)
                .build();
    }

    private Object parseValue(String value, Attribute attribute) throws IOException {
        switch (attribute.getType()) {
            case INTEGER:
                try {
                    return Long.parseLong(value.trim());
                } catch (NumberFormatException e) {
                    throw new ValidationException("Неверный формат целого числа для атрибута " + attribute.getName());
                }
            case FLOAT:
                try {
                    return Double.parseDouble(value.trim());
                } catch (NumberFormatException e) {
                    throw new ValidationException("Неверный формат числа с плавающей точкой для атрибута " + attribute.getName());
                }
            case BOOLEAN:
                return Boolean.parseBoolean(value.trim());
            case DATE:
            case TIME:
            case DATETIME:
                return value.trim(); // Парсинг дат можно улучшить
            case ENUM:
                return value.trim();
            case COMPOSITE:
            case REFERENCE_ARRAY:
                // JSON строка
                return objectMapper.readValue(value, Object.class);
            case REFERENCE:
                // UUID строки
                return value.trim();
            default:
                return value.trim();
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ImportResult {
        private int successCount;
        private int errorCount;
        private List<String> errors;
    }
}
