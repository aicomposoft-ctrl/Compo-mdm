package com.compo.mdm.controller;

import com.compo.mdm.dto.ApprovalRequest;
import com.compo.mdm.dto.ApprovalResponse;
import com.compo.mdm.dto.RejectionRequest;
import com.compo.mdm.service.WorkflowInstanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/workflow-instances")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Workflow Instances", description = "API для управления экземплярами workflow и процессами утверждения")
public class WorkflowInstanceController {

    private final WorkflowInstanceService workflowInstanceService;

    @PostMapping("/{id}/approve")
    @Operation(summary = "Утвердить изменения")
    @PreAuthorize("hasPermission(#id, 'WORKFLOW_INSTANCE', 'APPROVE')")
    public ResponseEntity<ApprovalResponse> approveChanges(
            @PathVariable UUID id,
            @Valid @RequestBody ApprovalRequest request) {
        log.debug("POST /api/v1/workflow-instances/{}/approve - Approving changes", id);
        ApprovalResponse response = workflowInstanceService.approveChanges(id, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Отклонить изменения")
    @PreAuthorize("hasPermission(#id, 'WORKFLOW_INSTANCE', 'REJECT')")
    public ResponseEntity<ApprovalResponse> rejectChanges(
            @PathVariable UUID id,
            @Valid @RequestBody RejectionRequest request) {
        log.debug("POST /api/v1/workflow-instances/{}/reject - Rejecting changes", id);
        ApprovalResponse response = workflowInstanceService.rejectChanges(id, request);
        return ResponseEntity.ok(response);
    }
}
