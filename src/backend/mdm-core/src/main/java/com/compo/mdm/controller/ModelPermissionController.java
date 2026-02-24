package com.compo.mdm.controller;

import com.compo.mdm.entity.ModelPermission;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.ModelPermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/models/{modelId}/permissions")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class ModelPermissionController {

    private final ModelPermissionService modelPermissionService;

    @PostMapping("/roles/{roleId}")
    public ResponseEntity<ModelPermission> setModelPermissions(
            @PathVariable UUID modelId,
            @PathVariable UUID roleId,
            @RequestBody List<String> permissions
    ) {
        log.debug("Setting permissions for model {} and role {}", modelId, roleId);
        UUID userId = SecurityUtils.getCurrentUserId();
        ModelPermission response = modelPermissionService.setModelPermissions(
                modelId, roleId, permissions, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ModelPermission>> getModelPermissions(
            @PathVariable UUID modelId
    ) {
        log.debug("Getting permissions for model: {}", modelId);
        List<ModelPermission> permissions = modelPermissionService.getModelPermissions(modelId);
        return ResponseEntity.ok(permissions);
    }

    @DeleteMapping("/roles/{roleId}")
    public ResponseEntity<Void> deleteModelPermissions(
            @PathVariable UUID modelId,
            @PathVariable UUID roleId
    ) {
        log.debug("Deleting permissions for model {} and role {}", modelId, roleId);
        modelPermissionService.deleteModelPermissions(modelId, roleId);
        return ResponseEntity.ok().build();
    }
}
