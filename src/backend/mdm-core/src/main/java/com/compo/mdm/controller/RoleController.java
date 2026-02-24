package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateRoleRequest;
import com.compo.mdm.dto.RoleResponse;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.RoleService;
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
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class RoleController {

    private final RoleService roleService;

    @PostMapping
    public ResponseEntity<RoleResponse> createRole(
            @Valid @RequestBody CreateRoleRequest request
    ) {
        log.debug("Creating role: {}", request.getName());
        UUID userId = SecurityUtils.getCurrentUserId();
        RoleResponse response = roleService.createRole(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<RoleResponse>> getAllRoles() {
        log.debug("Getting all roles");
        List<RoleResponse> roles = roleService.getAllRoles();
        return ResponseEntity.ok(roles);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleResponse> getRoleById(@PathVariable UUID id) {
        log.debug("Getting role by id: {}", id);
        RoleResponse role = roleService.getRoleById(id);
        return ResponseEntity.ok(role);
    }

    @PutMapping("/{id}/permissions")
    public ResponseEntity<RoleResponse> updateRolePermissions(
            @PathVariable UUID id,
            @RequestBody List<UUID> permissionIds
    ) {
        log.debug("Updating permissions for role: {}", id);
        UUID userId = SecurityUtils.getCurrentUserId();
        RoleResponse response = roleService.updateRolePermissions(id, permissionIds, userId);
        return ResponseEntity.ok(response);
    }
}
