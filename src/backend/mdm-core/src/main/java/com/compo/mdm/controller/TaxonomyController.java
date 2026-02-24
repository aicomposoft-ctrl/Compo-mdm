package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.service.TaxonomyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/taxonomies")
@RequiredArgsConstructor
@Slf4j
public class TaxonomyController {

    private final TaxonomyService taxonomyService;

    @PostMapping
    public ResponseEntity<TaxonomyResponse> createTaxonomy(
            @Valid @RequestBody CreateTaxonomyRequest request) {
        log.debug("POST /api/v1/taxonomies - Creating taxonomy: {}", request.getName());

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        TaxonomyResponse response = taxonomyService.createTaxonomy(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaxonomyResponse> getTaxonomyById(@PathVariable UUID id) {
        log.debug("GET /api/v1/taxonomies/{}", id);
        TaxonomyResponse response = taxonomyService.getTaxonomyById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/model/{modelId}")
    public ResponseEntity<List<TaxonomyResponse>> getTaxonomiesByModelId(@PathVariable UUID modelId) {
        log.debug("GET /api/v1/taxonomies/model/{}", modelId);
        List<TaxonomyResponse> response = taxonomyService.getTaxonomiesByModelId(modelId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{taxonomyId}/categories")
    public ResponseEntity<TaxonomyCategoryResponse> createCategory(
            @PathVariable UUID taxonomyId,
            @Valid @RequestBody CreateTaxonomyCategoryRequest request) {
        log.debug("POST /api/v1/taxonomies/{}/categories - Creating category: {}", taxonomyId, request.getName());

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        TaxonomyCategoryResponse response = taxonomyService.createCategory(taxonomyId, request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{taxonomyId}/categories")
    public ResponseEntity<List<TaxonomyCategoryResponse>> getCategoriesByTaxonomyId(
            @PathVariable UUID taxonomyId,
            @RequestParam(required = false, defaultValue = "true") boolean includeChildren) {
        log.debug("GET /api/v1/taxonomies/{}/categories?includeChildren={}", taxonomyId, includeChildren);
        List<TaxonomyCategoryResponse> response = taxonomyService.getCategoriesByTaxonomyId(taxonomyId, includeChildren);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/records/{recordId}/assign")
    public ResponseEntity<RecordTaxonomyAssignmentResponse> assignRecordToCategory(
            @PathVariable UUID recordId,
            @Valid @RequestBody AssignRecordToCategoryRequest request) {
        log.debug("POST /api/v1/taxonomies/records/{}/assign - Assigning to category: {}", recordId, request.getCategoryId());

        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        RecordTaxonomyAssignmentResponse response = taxonomyService.assignRecordToCategory(recordId, request.getCategoryId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/records/{recordId}/categories")
    public ResponseEntity<RecordCategoriesResponse> getRecordCategories(@PathVariable UUID recordId) {
        log.debug("GET /api/v1/taxonomies/records/{}/categories", recordId);
        RecordCategoriesResponse response = taxonomyService.getRecordCategories(recordId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/records/{recordId}/categories/{categoryId}")
    public ResponseEntity<Void> removeRecordFromCategory(
            @PathVariable UUID recordId,
            @PathVariable UUID categoryId) {
        log.debug("DELETE /api/v1/taxonomies/records/{}/categories/{}", recordId, categoryId);
        taxonomyService.removeRecordFromCategory(recordId, categoryId);
        return ResponseEntity.noContent().build();
    }
}
