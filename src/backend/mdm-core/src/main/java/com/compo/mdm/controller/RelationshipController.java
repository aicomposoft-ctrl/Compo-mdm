package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.service.RelationshipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/relationships")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Relationships", description = "API для управления связями между записями")
public class RelationshipController {

    private final RelationshipService relationshipService;

    @PostMapping
    @PreAuthorize("hasPermission('RELATIONSHIP', 'CREATE')")
    @Operation(summary = "Создать связь между записями")
    public ResponseEntity<RelationshipResponse> createRelationship(
            @Valid @RequestBody CreateRelationshipRequest request) {
        log.debug("POST /api/v1/relationships - Creating relationship");
        RelationshipResponse response = relationshipService.createRelationship(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить связь по ID")
    public ResponseEntity<RelationshipResponse> getRelationshipById(@PathVariable UUID id) {
        log.debug("GET /api/v1/relationships/{}", id);
        RelationshipResponse response = relationshipService.getRelationshipById(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasPermission('RELATIONSHIP', 'DELETE')")
    @Operation(summary = "Удалить связь")
    public ResponseEntity<Void> deleteRelationship(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/relationships/{}", id);
        relationshipService.deleteRelationship(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/records/{recordId}")
    @Operation(summary = "Получить все связи для записи")
    public ResponseEntity<List<RelationshipResponse>> getRelationshipsByRecordId(
            @PathVariable UUID recordId) {
        log.debug("GET /api/v1/relationships/records/{}", recordId);
        List<RelationshipResponse> response = relationshipService.getRelationshipsByRecordId(recordId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/graph/{recordId}")
    @Operation(summary = "Получить граф связей для записи")
    public ResponseEntity<GraphResponse> getRelationshipGraph(
            @PathVariable UUID recordId,
            @Parameter(description = "Максимальная глубина графа (1-5)")
            @RequestParam(required = false, defaultValue = "2") Integer depth,
            @Parameter(description = "Фильтр по типу связи")
            @RequestParam(required = false) UUID relationshipTypeFilter,
            @Parameter(description = "Фильтр по модели")
            @RequestParam(required = false) UUID modelFilter) {
        log.debug("GET /api/v1/relationships/graph/{} - depth: {}", recordId, depth);
        GraphResponse response = relationshipService.getRelationshipGraph(recordId, depth, relationshipTypeFilter, modelFilter);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/batch")
    @PreAuthorize("hasPermission('RELATIONSHIP', 'CREATE')")
    @Operation(summary = "Массовое создание связей")
    public ResponseEntity<BatchCreateRelationshipResponse> batchCreateRelationships(
            @Valid @RequestBody BatchCreateRelationshipRequest request) {
        log.debug("POST /api/v1/relationships/batch - Creating {} relationships", request.getSourceRecordIds().size());
        BatchCreateRelationshipResponse response = relationshipService.batchCreateRelationships(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
