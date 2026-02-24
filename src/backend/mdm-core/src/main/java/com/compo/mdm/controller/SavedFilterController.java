package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.service.SavedFilterService;
import com.compo.mdm.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/models/{modelId}/saved-filters")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Saved Filters", description = "API для управления сохраненными фильтрами поиска")
public class SavedFilterController {

    private final SavedFilterService savedFilterService;

    @PostMapping
    @Operation(summary = "Создать сохраненный фильтр")
    public ResponseEntity<SavedFilterResponse> createSavedFilter(
            @PathVariable UUID modelId,
            @Valid @RequestBody CreateSavedFilterRequest request) {
        log.debug("POST /api/v1/models/{}/saved-filters", modelId);

        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        SavedFilterResponse response = savedFilterService.createSavedFilter(modelId, request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Получить список сохраненных фильтров")
    public ResponseEntity<List<SavedFilterResponse>> getSavedFilters(@PathVariable UUID modelId) {
        log.debug("GET /api/v1/models/{}/saved-filters", modelId);

        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        List<SavedFilterResponse> response = savedFilterService.getSavedFilters(modelId, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить сохраненный фильтр по ID")
    public ResponseEntity<SavedFilterResponse> getSavedFilterById(
            @PathVariable UUID modelId,
            @PathVariable UUID id) {
        log.debug("GET /api/v1/models/{}/saved-filters/{}", modelId, id);

        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        SavedFilterResponse response = savedFilterService.getSavedFilterById(id, userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить сохраненный фильтр")
    public ResponseEntity<SavedFilterResponse> updateSavedFilter(
            @PathVariable UUID modelId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSavedFilterRequest request) {
        log.debug("PUT /api/v1/models/{}/saved-filters/{}", modelId, id);

        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        SavedFilterResponse response = savedFilterService.updateSavedFilter(id, request, userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить сохраненный фильтр")
    public ResponseEntity<Void> deleteSavedFilter(
            @PathVariable UUID modelId,
            @PathVariable UUID id) {
        log.debug("DELETE /api/v1/models/{}/saved-filters/{}", modelId, id);

        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        savedFilterService.deleteSavedFilter(id, userId);
        return ResponseEntity.noContent().build();
    }
}
