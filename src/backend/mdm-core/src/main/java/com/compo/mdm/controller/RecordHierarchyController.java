package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.service.RecordHierarchyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/models/{modelId}/records/{recordId}/hierarchy")
@RequiredArgsConstructor
@Slf4j
public class RecordHierarchyController {

    private final RecordHierarchyService recordHierarchyService;

    @PostMapping
    public ResponseEntity<RecordHierarchyResponse> setParent(
            @PathVariable UUID modelId,
            @PathVariable UUID recordId,
            @RequestParam(required = false, defaultValue = "default") String hierarchyType,
            @Valid @RequestBody CreateRecordHierarchyRequest request) {
        log.debug("POST /api/v1/models/{}/records/{}/hierarchy - Setting parent: {}", modelId, recordId, request.getParentRecordId());

        RecordHierarchyResponse response = recordHierarchyService.setParent(
                recordId,
                request.getParentRecordId(),
                hierarchyType != null ? hierarchyType : request.getHierarchyType() != null ? request.getHierarchyType() : "default",
                UUID.randomUUID() // TODO: Получать из security context
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping
    public ResponseEntity<Void> removeParent(
            @PathVariable UUID modelId,
            @PathVariable UUID recordId,
            @RequestParam(required = false, defaultValue = "default") String hierarchyType) {
        log.debug("DELETE /api/v1/models/{}/records/{}/hierarchy - Removing parent", modelId, recordId);

        recordHierarchyService.removeParent(recordId, hierarchyType);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<RecordHierarchyTreeResponse> getHierarchyTree(
            @PathVariable UUID modelId,
            @PathVariable UUID recordId,
            @RequestParam(required = false, defaultValue = "default") String hierarchyType) {
        log.debug("GET /api/v1/models/{}/records/{}/hierarchy - Getting hierarchy tree", modelId, recordId);

        RecordHierarchyTreeResponse response = recordHierarchyService.getHierarchyTree(recordId, hierarchyType);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/children")
    public ResponseEntity<List<RecordHierarchyResponse>> getChildren(
            @PathVariable UUID modelId,
            @PathVariable UUID recordId,
            @RequestParam(required = false, defaultValue = "default") String hierarchyType) {
        log.debug("GET /api/v1/models/{}/records/{}/hierarchy/children - Getting children", modelId, recordId);

        List<RecordHierarchyResponse> response = recordHierarchyService.getChildren(recordId, hierarchyType);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/parents")
    public ResponseEntity<List<RecordHierarchyResponse>> getParents(
            @PathVariable UUID modelId,
            @PathVariable UUID recordId,
            @RequestParam(required = false, defaultValue = "default") String hierarchyType) {
        log.debug("GET /api/v1/models/{}/records/{}/hierarchy/parents - Getting parents", modelId, recordId);

        List<RecordHierarchyResponse> response = recordHierarchyService.getParents(recordId, hierarchyType);
        return ResponseEntity.ok(response);
    }
}
