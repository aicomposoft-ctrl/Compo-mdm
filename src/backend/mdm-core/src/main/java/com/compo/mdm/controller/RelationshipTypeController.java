package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateRelationshipTypeRequest;
import com.compo.mdm.dto.RelationshipTypeResponse;
import com.compo.mdm.service.RelationshipTypeService;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/v1/relationships/types")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Relationship Types", description = "API для управления типами связей")
public class RelationshipTypeController {

    private final RelationshipTypeService relationshipTypeService;

    @GetMapping
    @Operation(summary = "Получить список типов связей", description = "Возвращает все типы связей или только активные")
    public ResponseEntity<List<RelationshipTypeResponse>> getAllRelationshipTypes(
            @RequestParam(required = false, defaultValue = "false") Boolean activeOnly) {
        log.debug("GET /api/v1/relationships/types - activeOnly: {}", activeOnly);
        
        List<RelationshipTypeResponse> types;
        if (Boolean.TRUE.equals(activeOnly)) {
            types = relationshipTypeService.getActiveRelationshipTypes();
        } else {
            types = relationshipTypeService.getAllRelationshipTypes();
        }
        
        return ResponseEntity.ok(types);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить тип связи по ID")
    public ResponseEntity<RelationshipTypeResponse> getRelationshipTypeById(@PathVariable UUID id) {
        log.debug("GET /api/v1/relationships/types/{}", id);
        RelationshipTypeResponse response = relationshipTypeService.getRelationshipTypeById(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Создать тип связи", description = "Только для администраторов")
    public ResponseEntity<RelationshipTypeResponse> createRelationshipType(
            @Valid @RequestBody CreateRelationshipTypeRequest request) {
        log.debug("POST /api/v1/relationships/types - Creating relationship type: {}", request.getName());
        RelationshipTypeResponse response = relationshipTypeService.createRelationshipType(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
