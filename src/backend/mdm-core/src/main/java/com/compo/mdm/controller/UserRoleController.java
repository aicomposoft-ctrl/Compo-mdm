package com.compo.mdm.controller;

import com.compo.mdm.dto.RoleResponse;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.UserRoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/{userId}/roles")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class UserRoleController {

    private final UserRoleService userRoleService;

    @PostMapping("/{roleId}")
    public ResponseEntity<Void> assignRoleToUser(
            @PathVariable UUID userId,
            @PathVariable UUID roleId
    ) {
        log.debug("Assigning role {} to user {}", roleId, userId);
        UUID assignedBy = SecurityUtils.getCurrentUserId();
        userRoleService.assignRoleToUser(userId, roleId, assignedBy);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{roleId}")
    public ResponseEntity<Void> removeRoleFromUser(
            @PathVariable UUID userId,
            @PathVariable UUID roleId
    ) {
        log.debug("Removing role {} from user {}", roleId, userId);
        userRoleService.removeRoleFromUser(userId, roleId);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<RoleResponse>> getUserRoles(@PathVariable UUID userId) {
        log.debug("Getting roles for user: {}", userId);
        // TODO: Convert Role entities to RoleResponse DTOs
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/permissions")
    public ResponseEntity<Set<Permission>> getUserPermissions(@PathVariable UUID userId) {
        log.debug("Getting permissions for user: {}", userId);
        Set<Permission> permissions = userRoleService.getUserPermissions(userId);
        return ResponseEntity.ok(permissions);
    }
}
