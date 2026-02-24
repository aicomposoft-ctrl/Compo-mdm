package com.compo.mdm.controller;

import com.compo.mdm.dto.ChangeRequestResponse;
import com.compo.mdm.dto.SubmitChangeRequestRequest;
import com.compo.mdm.service.ChangeRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/change-requests")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Change Requests", description = "API для управления запросами на изменение записей")
public class ChangeRequestController {

    private final ChangeRequestService changeRequestService;

    @PostMapping("/records/{recordId}/submit")
    @Operation(summary = "Отправить запись на утверждение")
    @PreAuthorize("hasPermission(#recordId, 'RECORD', 'UPDATE')")
    public ResponseEntity<ChangeRequestResponse> submitForApproval(
            @PathVariable UUID recordId,
            @Valid @RequestBody SubmitChangeRequestRequest request) {
        log.debug("POST /api/v1/change-requests/records/{}/submit - Submitting for approval", recordId);
        ChangeRequestResponse response = changeRequestService.submitForApproval(recordId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить запрос на изменение по ID")
    @PreAuthorize("hasPermission('CHANGE_REQUEST', 'READ')")
    public ResponseEntity<ChangeRequestResponse> getChangeRequestById(@PathVariable UUID id) {
        log.debug("GET /api/v1/change-requests/{} - Getting change request", id);
        ChangeRequestResponse response = changeRequestService.getChangeRequestById(id);
        return ResponseEntity.ok(response);
    }
}
