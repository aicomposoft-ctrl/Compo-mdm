package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateWorkflowRequest;
import com.compo.mdm.dto.WorkflowResponse;
import com.compo.mdm.service.WorkflowService;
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
@RequestMapping("/api/v1/workflows")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Workflow Management", description = "API для управления workflow и процессами утверждения")
public class WorkflowController {

    private final WorkflowService workflowService;

    @PostMapping("/models/{modelId}")
    @Operation(summary = "Создать workflow для модели")
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'CREATE_WORKFLOW')")
    public ResponseEntity<WorkflowResponse> createWorkflow(
            @PathVariable UUID modelId,
            @Valid @RequestBody CreateWorkflowRequest request) {
        log.debug("POST /api/v1/workflows/models/{} - Creating workflow", modelId);
        WorkflowResponse response = workflowService.createWorkflow(modelId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить workflow по ID")
    @PreAuthorize("hasPermission('WORKFLOW', 'READ')")
    public ResponseEntity<WorkflowResponse> getWorkflowById(@PathVariable UUID id) {
        log.debug("GET /api/v1/workflows/{} - Getting workflow", id);
        WorkflowResponse response = workflowService.getWorkflowById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/models/{modelId}")
    @Operation(summary = "Получить список workflow для модели")
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
    public ResponseEntity<List<WorkflowResponse>> getWorkflowsByModelId(@PathVariable UUID modelId) {
        log.debug("GET /api/v1/workflows/models/{} - Getting workflows for model", modelId);
        List<WorkflowResponse> workflows = workflowService.getWorkflowsByModelId(modelId);
        return ResponseEntity.ok(workflows);
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Активировать workflow")
    @PreAuthorize("hasPermission(#id, 'WORKFLOW', 'UPDATE')")
    public ResponseEntity<WorkflowResponse> activateWorkflow(@PathVariable UUID id) {
        log.debug("POST /api/v1/workflows/{}/activate - Activating workflow", id);
        WorkflowResponse response = workflowService.activateWorkflow(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Деактивировать workflow")
    @PreAuthorize("hasPermission(#id, 'WORKFLOW', 'UPDATE')")
    public ResponseEntity<WorkflowResponse> deactivateWorkflow(@PathVariable UUID id) {
        log.debug("POST /api/v1/workflows/{}/deactivate - Deactivating workflow", id);
        WorkflowResponse response = workflowService.deactivateWorkflow(id);
        return ResponseEntity.ok(response);
    }
}
