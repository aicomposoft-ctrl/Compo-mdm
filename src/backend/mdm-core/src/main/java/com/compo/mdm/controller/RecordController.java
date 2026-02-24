package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.service.RecordService;
import com.compo.mdm.service.RecordImportExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/models/{modelId}/records")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Records", description = "API для управления записями данных")
public class RecordController {

    private final RecordService recordService;
    private final RecordImportExportService importExportService;

    @PostMapping
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'CREATE')")
    public ResponseEntity<RecordResponse> createRecord(
            @PathVariable UUID modelId,
            @Valid @RequestBody CreateRecordRequest request) {
        log.debug("POST /api/v1/models/{}/records - Creating record", modelId);

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        RecordResponse response = recordService.createRecord(modelId, request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
    public ResponseEntity<?> getRecordsByModelId(
            @PathVariable UUID modelId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false, defaultValue = "true") Boolean includeChildren,
            @RequestParam Map<String, String> allParams) {
        log.debug("GET /api/v1/models/{}/records - search={}, status={}, sort={}, order={}, page={}, size={}, categoryId={}, includeChildren={}", 
                modelId, search, status, sort, order, page, size, categoryId, includeChildren);

        // Парсинг фильтров из query params (формат: filter[attributeName][operator]=value)
        Map<String, Map<String, String>> filters = parseFilters(allParams);

        // Если все параметры null (не переданы), возвращаем простой список (для обратной совместимости)
        // Если хотя бы один параметр передан, используем поиск с пагинацией
        boolean hasAnyParams = search != null || status != null || sort != null || order != null || 
                               page != null || size != null || categoryId != null || !filters.isEmpty();
        
        if (!hasAnyParams) {
            List<RecordResponse> response = recordService.getRecordsByModelId(modelId);
            return ResponseEntity.ok(response);
        }

        // Создание параметров поиска
        SearchRecordsParams params = new SearchRecordsParams();
        params.setSearch(search);
        params.setStatus(status != null ? status : "active");
        params.setSort(sort != null ? sort : "createdAt");
        params.setOrder(order != null ? order : "desc");
        params.setPage(page != null ? page : 0);
        params.setSize(size != null ? size : 20);
        params.setFilters(filters);
        params.setCategoryId(categoryId);
        params.setIncludeChildren(includeChildren);

        // Используем поиск с пагинацией
        try {
            PagedResponse<RecordResponse> response = recordService.searchRecords(modelId, params);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error searching records for model {}: {}", modelId, e.getMessage(), e);
            throw e; // Пробрасываем исключение для обработки в GlobalExceptionHandler
        }
    }

    /**
     * Парсит фильтры из query params в формате filter[attributeName][operator]=value
     * Пример: filter[price][gte]=1000&filter[category][equals]=Электроника
     */
    private Map<String, Map<String, String>> parseFilters(Map<String, String> allParams) {
        Map<String, Map<String, String>> filters = new HashMap<>();
        
        for (Map.Entry<String, String> entry : allParams.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            
            // Проверяем, что ключ начинается с "filter["
            if (key.startsWith("filter[") && key.contains("][") && key.endsWith("]")) {
                try {
                    // Извлекаем имя атрибута и оператор
                    // Пример: filter[price][gte] -> attributeName=price, operator=gte
                    String filterPart = key.substring(7, key.length() - 1); // Убираем "filter[" и "]"
                    int operatorStart = filterPart.indexOf("][");
                    
                    if (operatorStart > 0) {
                        String attributeName = filterPart.substring(0, operatorStart);
                        String operator = filterPart.substring(operatorStart + 2);
                        
                        // Добавляем фильтр
                        filters.computeIfAbsent(attributeName, k -> new HashMap<>()).put(operator, value);
                    }
                } catch (Exception e) {
                    log.warn("Error parsing filter parameter {}: {}", key, e.getMessage());
                }
            }
        }
        
        return filters;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'RECORD', 'UPDATE')")
    public ResponseEntity<RecordResponse> updateRecord(
            @PathVariable UUID modelId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRecordRequest request) {
        log.debug("PUT /api/v1/models/{}/records/{} - Updating record", modelId, id);

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        RecordResponse response = recordService.updateRecord(modelId, id, request, userId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'RECORD', 'UPDATE')")
    public ResponseEntity<RecordResponse> patchRecord(
            @PathVariable UUID modelId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRecordRequest request) {
        log.debug("PATCH /api/v1/models/{}/records/{} - Partially updating record", modelId, id);

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        RecordResponse response = recordService.updateRecord(modelId, id, request, userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRecord(
            @PathVariable UUID modelId,
            @PathVariable UUID id) {
        log.debug("DELETE /api/v1/models/{}/records/{} - Deleting record", modelId, id);

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        recordService.deleteRecord(modelId, id, userId);
        return ResponseEntity.noContent().build();
    }

    // Версионирование - более специфичные маршруты должны быть ПЕРЕД общим /{id}
    @GetMapping("/{id}/versions/{version}")
    public ResponseEntity<RecordVersionResponse> getRecordVersion(
            @PathVariable UUID modelId,
            @PathVariable UUID id,
            @PathVariable Integer version) {
        log.debug("GET /api/v1/models/{}/records/{}/versions/{}", modelId, id, version);
        RecordVersionResponse response = recordService.getRecordVersion(modelId, id, version);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/versions")
    public ResponseEntity<RecordVersionsResponse> getRecordVersions(
            @PathVariable UUID modelId,
            @PathVariable UUID id) {
        log.debug("GET /api/v1/models/{}/records/{}/versions", modelId, id);
        RecordVersionsResponse response = recordService.getRecordVersions(modelId, id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/versions/{version}/restore")
    public ResponseEntity<RecordResponse> restoreRecordVersion(
            @PathVariable UUID modelId,
            @PathVariable UUID id,
            @PathVariable Integer version) {
        log.debug("POST /api/v1/models/{}/records/{}/versions/{}/restore", modelId, id, version);

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        RecordResponse response = recordService.restoreRecordVersion(modelId, id, version, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'RECORD', 'READ')")
    public ResponseEntity<RecordResponse> getRecordById(
            @PathVariable UUID modelId,
            @PathVariable UUID id) {
        log.debug("GET /api/v1/models/{}/records/{}", modelId, id);
        RecordResponse response = recordService.getRecordById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Экспорт записей",
            description = "Экспортирует все записи модели в CSV или JSON формате"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Экспорт успешно выполнен"),
            @ApiResponse(responseCode = "404", description = "Модель не найдена")
    })
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportRecords(
            @Parameter(description = "ID модели")
            @PathVariable UUID modelId,
            @Parameter(description = "Формат экспорта: csv или json", example = "csv")
            @RequestParam(defaultValue = "csv") String format) {
        log.debug("GET /api/v1/models/{}/records/export - format: {}", modelId, format);

        try {
            byte[] data;
            String contentType;
            String filename;

            if ("json".equalsIgnoreCase(format)) {
                data = importExportService.exportToJson(modelId);
                contentType = MediaType.APPLICATION_JSON_VALUE;
                filename = "records_export.json";
            } else {
                data = importExportService.exportToCsv(modelId);
                contentType = "text/csv";
                filename = "records_export.csv";
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(contentType));
            headers.setContentDispositionFormData("attachment", filename);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(data);
        } catch (IOException e) {
            log.error("Error exporting records: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Operation(
            summary = "Импорт записей",
            description = "Импортирует записи из CSV или JSON файла в модель"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Импорт выполнен (может содержать ошибки)"),
            @ApiResponse(responseCode = "404", description = "Модель не найдена"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации файла")
    })
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RecordImportExportService.ImportResult> importRecords(
            @Parameter(description = "ID модели")
            @PathVariable UUID modelId,
            @Parameter(description = "Файл для импорта (CSV или JSON)")
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "Формат файла: csv или json", example = "csv")
            @RequestParam(defaultValue = "csv") String format) {
        log.debug("POST /api/v1/models/{}/records/import - format: {}", modelId, format);

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();

        try {
            RecordImportExportService.ImportResult result;
            if ("json".equalsIgnoreCase(format)) {
                result = importExportService.importFromJson(modelId, file, userId);
            } else {
                result = importExportService.importFromCsv(modelId, file, userId);
            }
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            log.error("Error importing records: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
