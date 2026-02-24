package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateDataSourceRequest;
import com.compo.mdm.dto.DataSourceMonitoringResponse;
import com.compo.mdm.dto.DataSourceResponse;
import com.compo.mdm.dto.IntegrationMonitoringSummaryResponse;
import com.compo.mdm.dto.UpdateDataSourceRequest;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.DataSourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/data-sources")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Data Sources", description = "API для управления источниками данных")
public class DataSourceController {

    private final DataSourceService dataSourceService;

    @PostMapping
    @Operation(summary = "Создать новый источник данных")
    public ResponseEntity<DataSourceResponse> createDataSource(
            @Valid @RequestBody CreateDataSourceRequest request
    ) {
        log.debug("POST /api/v1/data-sources");
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataSourceResponse response = dataSourceService.createDataSource(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить источник данных по ID")
    public ResponseEntity<DataSourceResponse> getDataSource(@PathVariable UUID id) {
        log.debug("GET /api/v1/data-sources/{}", id);
        DataSourceResponse response = dataSourceService.getDataSource(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Получить список источников данных с пагинацией")
    public ResponseEntity<Page<DataSourceResponse>> getAllDataSources(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        log.debug("GET /api/v1/data-sources?page={}&size={}&search={}", page, size, search);
        Pageable pageable = PageRequest.of(page, size);
        Page<DataSourceResponse> response = dataSourceService.getAllDataSources(pageable, search);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Получить источники данных по статусу")
    public ResponseEntity<List<DataSourceResponse>> getDataSourcesByStatus(
            @PathVariable DataSource.Status status
    ) {
        log.debug("GET /api/v1/data-sources/status/{}", status);
        List<DataSourceResponse> response = dataSourceService.getDataSourcesByStatus(status);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/type/{sourceType}")
    @Operation(summary = "Получить источники данных по типу")
    public ResponseEntity<List<DataSourceResponse>> getDataSourcesByType(
            @PathVariable DataSource.SourceType sourceType
    ) {
        log.debug("GET /api/v1/data-sources/type/{}", sourceType);
        List<DataSourceResponse> response = dataSourceService.getDataSourcesByType(sourceType);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить источник данных")
    public ResponseEntity<DataSourceResponse> updateDataSource(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDataSourceRequest request
    ) {
        log.debug("PUT /api/v1/data-sources/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataSourceResponse response = dataSourceService.updateDataSource(id, request, userId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Обновить статус источника данных")
    public ResponseEntity<DataSourceResponse> updateStatus(
            @PathVariable UUID id,
            @RequestParam DataSource.Status status
    ) {
        log.debug("PATCH /api/v1/data-sources/{}/status?status={}", id, status);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataSourceResponse response = dataSourceService.updateStatus(id, status, userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить источник данных")
    public ResponseEntity<Void> deleteDataSource(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/data-sources/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        dataSourceService.deleteDataSource(id, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/monitoring")
    @Operation(summary = "Получить мониторинг источника данных")
    public ResponseEntity<DataSourceMonitoringResponse> getDataSourceMonitoring(@PathVariable UUID id) {
        log.debug("GET /api/v1/data-sources/{}/monitoring", id);
        DataSourceMonitoringResponse response = dataSourceService.getDataSourceMonitoring(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/monitoring/summary")
    @Operation(summary = "Получить сводку мониторинга всех интеграций")
    public ResponseEntity<IntegrationMonitoringSummaryResponse> getIntegrationMonitoringSummary() {
        log.debug("GET /api/v1/data-sources/monitoring/summary");
        IntegrationMonitoringSummaryResponse response = dataSourceService.getIntegrationMonitoringSummary();
        return ResponseEntity.ok(response);
    }
}
