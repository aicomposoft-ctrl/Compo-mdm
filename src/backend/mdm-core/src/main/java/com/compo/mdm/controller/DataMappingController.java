package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateDataMappingRequest;
import com.compo.mdm.dto.DataMappingResponse;
import com.compo.mdm.dto.UpdateDataMappingRequest;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.DataMappingService;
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
@RequestMapping("/api/v1/data-mappings")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Data Mappings", description = "API для управления маппингом и трансформацией данных")
public class DataMappingController {

    private final DataMappingService dataMappingService;

    @PostMapping
    @Operation(summary = "Создать новый маппинг данных")
    public ResponseEntity<DataMappingResponse> createDataMapping(
            @Valid @RequestBody CreateDataMappingRequest request
    ) {
        log.debug("POST /api/v1/data-mappings");
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataMappingResponse response = dataMappingService.createDataMapping(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить маппинг по ID")
    public ResponseEntity<DataMappingResponse> getDataMapping(@PathVariable UUID id) {
        log.debug("GET /api/v1/data-mappings/{}", id);
        DataMappingResponse response = dataMappingService.getDataMapping(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Получить список маппингов с пагинацией")
    public ResponseEntity<Page<DataMappingResponse>> getAllDataMappings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        log.debug("GET /api/v1/data-mappings?page={}&size={}&search={}", page, size, search);
        Pageable pageable = PageRequest.of(page, size);
        Page<DataMappingResponse> response = dataMappingService.getAllDataMappings(pageable, search);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/data-source/{dataSourceId}")
    @Operation(summary = "Получить маппинги по источнику данных")
    public ResponseEntity<List<DataMappingResponse>> getDataMappingsByDataSource(
            @PathVariable UUID dataSourceId
    ) {
        log.debug("GET /api/v1/data-mappings/data-source/{}", dataSourceId);
        List<DataMappingResponse> response = dataMappingService.getDataMappingsByDataSource(dataSourceId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/model/{modelId}")
    @Operation(summary = "Получить маппинги по модели")
    public ResponseEntity<List<DataMappingResponse>> getDataMappingsByModel(
            @PathVariable UUID modelId
    ) {
        log.debug("GET /api/v1/data-mappings/model/{}", modelId);
        List<DataMappingResponse> response = dataMappingService.getDataMappingsByModel(modelId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/active")
    @Operation(summary = "Получить активные маппинги")
    public ResponseEntity<List<DataMappingResponse>> getActiveDataMappings() {
        log.debug("GET /api/v1/data-mappings/active");
        List<DataMappingResponse> response = dataMappingService.getActiveDataMappings();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить маппинг")
    public ResponseEntity<DataMappingResponse> updateDataMapping(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDataMappingRequest request
    ) {
        log.debug("PUT /api/v1/data-mappings/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataMappingResponse response = dataMappingService.updateDataMapping(id, request, userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить маппинг")
    public ResponseEntity<Void> deleteDataMapping(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/data-mappings/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        dataMappingService.deleteDataMapping(id, userId);
        return ResponseEntity.noContent().build();
    }
}
