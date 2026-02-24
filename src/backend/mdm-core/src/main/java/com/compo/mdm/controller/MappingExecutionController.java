package com.compo.mdm.controller;

import com.compo.mdm.dto.MappingExecutionResponse;
import com.compo.mdm.entity.MappingExecution;
import com.compo.mdm.service.MappingExecutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/mapping-executions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Mapping Executions", description = "API для просмотра истории выполнения маппинга")
public class MappingExecutionController {

    private final MappingExecutionService mappingExecutionService;

    @GetMapping("/{id}")
    @Operation(summary = "Получить выполнение маппинга по ID")
    public ResponseEntity<MappingExecutionResponse> getMappingExecution(@PathVariable UUID id) {
        log.debug("GET /api/v1/mapping-executions/{}", id);
        MappingExecutionResponse response = mappingExecutionService.getMappingExecution(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Получить список выполнений маппинга с пагинацией")
    public ResponseEntity<Page<MappingExecutionResponse>> getAllMappingExecutions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) UUID mappingId,
            @RequestParam(required = false) MappingExecution.Status status
    ) {
        log.debug("GET /api/v1/mapping-executions?page={}&size={}&mappingId={}&status={}", 
                page, size, mappingId, status);
        Pageable pageable = PageRequest.of(page, size);
        Page<MappingExecutionResponse> response = mappingExecutionService.getAllMappingExecutions(
                pageable, mappingId, status
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mapping/{mappingId}/status/{status}")
    @Operation(summary = "Получить выполнения маппинга по статусу")
    public ResponseEntity<List<MappingExecutionResponse>> getMappingExecutionsByStatus(
            @PathVariable UUID mappingId,
            @PathVariable MappingExecution.Status status
    ) {
        log.debug("GET /api/v1/mapping-executions/mapping/{}/status/{}", mappingId, status);
        List<MappingExecutionResponse> response = mappingExecutionService.getMappingExecutionsByStatus(mappingId, status);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/raw-data/{rawDataRecordId}")
    @Operation(summary = "Получить выполнения маппинга по записи необработанных данных")
    public ResponseEntity<List<MappingExecutionResponse>> getMappingExecutionsByRawDataRecord(
            @PathVariable UUID rawDataRecordId
    ) {
        log.debug("GET /api/v1/mapping-executions/raw-data/{}", rawDataRecordId);
        List<MappingExecutionResponse> response = mappingExecutionService.getMappingExecutionsByRawDataRecord(rawDataRecordId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mapping/{mappingId}/count")
    @Operation(summary = "Получить количество выполнений маппинга по статусу")
    public ResponseEntity<Long> getExecutionCountByStatus(
            @PathVariable UUID mappingId,
            @RequestParam MappingExecution.Status status
    ) {
        log.debug("GET /api/v1/mapping-executions/mapping/{}/count?status={}", mappingId, status);
        long count = mappingExecutionService.getExecutionCountByStatus(mappingId, status);
        return ResponseEntity.ok(count);
    }
}
