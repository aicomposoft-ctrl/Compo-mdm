package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateRoleDelegationRequest;
import com.compo.mdm.entity.RoleDelegation;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.RoleDelegationService;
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
@RequestMapping("/api/v1/role-delegations")
@RequiredArgsConstructor
@Slf4j
public class RoleDelegationController {

    private final RoleDelegationService roleDelegationService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RoleDelegation> createRoleDelegation(
            @Valid @RequestBody CreateRoleDelegationRequest request
    ) {
        log.debug("Creating role delegation");
        UUID delegatorId = SecurityUtils.getCurrentUserId();
        RoleDelegation response = roleDelegationService.delegateRole(request, delegatorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> revokeDelegation(@PathVariable UUID id) {
        log.debug("Revoking delegation: {}", id);
        UUID revokedBy = SecurityUtils.getCurrentUserId();
        roleDelegationService.revokeDelegation(id, revokedBy);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/users/{userId}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RoleDelegation>> getActiveDelegationsForUser(
            @PathVariable UUID userId
    ) {
        log.debug("Getting active delegations for user: {}", userId);
        List<RoleDelegation> delegations = roleDelegationService.getActiveDelegationsForUser(userId);
        return ResponseEntity.ok(delegations);
    }
}
