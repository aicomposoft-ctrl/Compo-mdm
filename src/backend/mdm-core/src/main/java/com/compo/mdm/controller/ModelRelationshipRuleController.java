package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateModelRelationshipRuleRequest;
import com.compo.mdm.dto.ModelRelationshipRuleResponse;
import com.compo.mdm.service.ModelRelationshipRuleService;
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
@RequestMapping("/api/v1/relationships/rules")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Model Relationship Rules", description = "API для управления правилами связей между моделями")
public class ModelRelationshipRuleController {

    private final ModelRelationshipRuleService modelRelationshipRuleService;

    @GetMapping("/models/{modelId}")
    @Operation(summary = "Получить правила для модели")
    public ResponseEntity<List<ModelRelationshipRuleResponse>> getRulesByModelId(
            @PathVariable UUID modelId) {
        log.debug("GET /api/v1/relationships/rules/models/{}", modelId);
        List<ModelRelationshipRuleResponse> response = modelRelationshipRuleService.getRulesByModelId(modelId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить правило по ID")
    public ResponseEntity<ModelRelationshipRuleResponse> getRuleById(@PathVariable UUID id) {
        log.debug("GET /api/v1/relationships/rules/{}", id);
        ModelRelationshipRuleResponse response = modelRelationshipRuleService.getRuleById(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasPermission(#request.sourceModelId, 'MODEL', 'UPDATE')")
    @Operation(summary = "Создать правило для моделей")
    public ResponseEntity<ModelRelationshipRuleResponse> createRule(
            @Valid @RequestBody CreateModelRelationshipRuleRequest request) {
        log.debug("POST /api/v1/relationships/rules - Creating rule");
        ModelRelationshipRuleResponse response = modelRelationshipRuleService.createRule(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    @Operation(summary = "Удалить правило")
    public ResponseEntity<Void> deleteRule(@PathVariable UUID id) {
        log.debug("DELETE /api/v1/relationships/rules/{}", id);
        modelRelationshipRuleService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }
}
