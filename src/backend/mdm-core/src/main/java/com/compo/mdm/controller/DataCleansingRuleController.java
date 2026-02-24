package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateDataCleansingRuleRequest;
import com.compo.mdm.dto.DataCleansingRuleResponse;
import com.compo.mdm.dto.UpdateDataCleansingRuleRequest;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.DataCleansingRuleService;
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
@RequestMapping("/api/v1/data-cleansing-rules")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Data Cleansing Rules", description = "API для управления правилами очистки данных")
public class DataCleansingRuleController {

    private final DataCleansingRuleService cleansingRuleService;

    @PostMapping
    @Operation(summary = "Создать новое правило очистки данных")
    public ResponseEntity<DataCleansingRuleResponse> createCleansingRule(
            @Valid @RequestBody CreateDataCleansingRuleRequest request
    ) {
        log.debug("POST /api/v1/data-cleansing-rules");
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataCleansingRuleResponse response = cleansingRuleService.createCleansingRule(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить правило очистки данных по ID")
    public ResponseEntity<DataCleansingRuleResponse> getCleansingRule(@PathVariable UUID id) {
        log.debug("GET /api/v1/data-cleansing-rules/{}", id);
        DataCleansingRuleResponse response = cleansingRuleService.getCleansingRule(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Получить список правил очистки данных с пагинацией")
    public ResponseEntity<Page<DataCleansingRuleResponse>> getAllCleansingRules(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        log.debug("GET /api/v1/data-cleansing-rules?page={}&size={}&search={}", page, size, search);
        Pageable pageable = PageRequest.of(page, size);
        Page<DataCleansingRuleResponse> response = cleansingRuleService.getAllCleansingRules(pageable, search);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/active")
    @Operation(summary = "Получить активные правила очистки данных")
    public ResponseEntity<List<DataCleansingRuleResponse>> getActiveCleansingRules(
            @RequestParam(required = false) UUID modelId,
            @RequestParam(required = false) UUID dataSourceId
    ) {
        log.debug("GET /api/v1/data-cleansing-rules/active?modelId={}&dataSourceId={}", modelId, dataSourceId);
        List<DataCleansingRuleResponse> response = cleansingRuleService.getActiveCleansingRules(modelId, dataSourceId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить правило очистки данных")
    public ResponseEntity<DataCleansingRuleResponse> updateCleansingRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDataCleansingRuleRequest request
    ) {
        log.debug("PUT /api/v1/data-cleansing-rules/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        DataCleansingRuleResponse response = cleansingRuleService.updateCleansingRule(id, request, userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить правило очистки данных")
    public ResponseEntity<Void> deleteCleansingRule(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/data-cleansing-rules/{}", id);
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        cleansingRuleService.deleteCleansingRule(id, userId);
        return ResponseEntity.noContent().build();
    }
}
