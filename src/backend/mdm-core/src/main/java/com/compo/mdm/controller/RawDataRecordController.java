package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateRawDataRecordRequest;
import com.compo.mdm.dto.RawDataRecordResponse;
import com.compo.mdm.entity.RawDataRecord;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.RawDataRecordService;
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
@RequestMapping("/api/v1/raw-data")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Raw Data", description = "API для работы с необработанными данными")
public class RawDataRecordController {

    private final RawDataRecordService rawDataRecordService;

    @PostMapping
    @Operation(summary = "Создать запись необработанных данных")
    public ResponseEntity<RawDataRecordResponse> createRawDataRecord(
            @Valid @RequestBody CreateRawDataRecordRequest request
    ) {
        log.debug("POST /api/v1/raw-data");
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        RawDataRecordResponse response = rawDataRecordService.createRawDataRecord(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить запись необработанных данных по ID")
    public ResponseEntity<RawDataRecordResponse> getRawDataRecord(@PathVariable UUID id) {
        log.debug("GET /api/v1/raw-data/{}", id);
        RawDataRecordResponse response = rawDataRecordService.getRawDataRecord(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Получить список записей необработанных данных с пагинацией")
    public ResponseEntity<Page<RawDataRecordResponse>> getAllRawDataRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) UUID dataSourceId,
            @RequestParam(required = false) RawDataRecord.Status status,
            @RequestParam(required = false) String search
    ) {
        log.debug("GET /api/v1/raw-data?page={}&size={}&dataSourceId={}&status={}&search={}", 
                page, size, dataSourceId, status, search);
        Pageable pageable = PageRequest.of(page, size);
        Page<RawDataRecordResponse> response = rawDataRecordService.getAllRawDataRecords(
                pageable, dataSourceId, status, search
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/data-source/{dataSourceId}")
    @Operation(summary = "Получить записи необработанных данных по источнику")
    public ResponseEntity<List<RawDataRecordResponse>> getRawDataRecordsByDataSource(
            @PathVariable UUID dataSourceId
    ) {
        log.debug("GET /api/v1/raw-data/data-source/{}", dataSourceId);
        List<RawDataRecordResponse> response = rawDataRecordService.getRawDataRecordsByDataSource(dataSourceId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Обновить статус записи необработанных данных")
    public ResponseEntity<RawDataRecordResponse> updateStatus(
            @PathVariable UUID id,
            @RequestParam RawDataRecord.Status status,
            @RequestParam(required = false) String errorMessage,
            @RequestParam(required = false) UUID processedRecordId
    ) {
        log.debug("PATCH /api/v1/raw-data/{}/status?status={}", id, status);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        RawDataRecordResponse response = rawDataRecordService.updateStatus(
                id, status, errorMessage, processedRecordId, userId
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить запись необработанных данных")
    public ResponseEntity<Void> deleteRawDataRecord(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/raw-data/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        rawDataRecordService.deleteRawDataRecord(id, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/pending/count")
    @Operation(summary = "Получить количество записей со статусом PENDING")
    public ResponseEntity<Long> getPendingCount(
            @RequestParam(required = false) UUID dataSourceId
    ) {
        log.debug("GET /api/v1/raw-data/pending/count?dataSourceId={}", dataSourceId);
        long count = rawDataRecordService.getPendingCount(dataSourceId);
        return ResponseEntity.ok(count);
    }
}
