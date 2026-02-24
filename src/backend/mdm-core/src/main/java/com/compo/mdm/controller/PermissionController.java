package com.compo.mdm.controller;

import com.compo.mdm.dto.CreatePermissionRequest;
import com.compo.mdm.dto.PermissionResponse;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.PermissionService;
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
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class PermissionController {

    private final PermissionService permissionService;

    @PostMapping
    public ResponseEntity<PermissionResponse> createPermission(
            @Valid @RequestBody CreatePermissionRequest request
    ) {
        log.debug("Creating permission: {}", request.getName());
        PermissionResponse response = permissionService.createPermission(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<PermissionResponse>> getAllPermissions() {
        log.debug("Getting all permissions");
        List<PermissionResponse> permissions = permissionService.getAllPermissions();
        return ResponseEntity.ok(permissions);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PermissionResponse> getPermissionById(@PathVariable UUID id) {
        log.debug("Getting permission by id: {}", id);
        PermissionResponse permission = permissionService.getPermissionById(id);
        return ResponseEntity.ok(permission);
    }

    @GetMapping("/resource-type/{resourceType}")
    public ResponseEntity<List<PermissionResponse>> getPermissionsByResourceType(
            @PathVariable Permission.ResourceType resourceType
    ) {
        log.debug("Getting permissions by resource type: {}", resourceType);
        List<PermissionResponse> permissions = permissionService.getPermissionsByResourceType(resourceType);
        return ResponseEntity.ok(permissions);
    }
}
