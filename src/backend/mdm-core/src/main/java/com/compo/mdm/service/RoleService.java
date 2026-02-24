package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRoleRequest;
import com.compo.mdm.dto.PermissionResponse;
import com.compo.mdm.dto.RoleResponse;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.entity.Role;
import com.compo.mdm.entity.RolePermission;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.PermissionRepository;
import com.compo.mdm.repository.RolePermissionRepository;
import com.compo.mdm.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final AuditLogService auditLogService;

    public RoleResponse createRole(CreateRoleRequest request, UUID createdBy) {
        log.debug("Creating role: {}", request.getName());

        // Валидация
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Название роли обязательно");
        }

        if (roleRepository.existsByName(request.getName())) {
            throw new ValidationException("Роль с названием '" + request.getName() + "' уже существует");
        }

        // Создание роли
        Role role = Role.builder()
                .name(request.getName())
                .description(request.getDescription())
                .build();
        role = roleRepository.save(role);

        // Назначение разрешений
        if (request.getPermissionIds() != null && !request.getPermissionIds().isEmpty()) {
            for (UUID permissionId : request.getPermissionIds()) {
                Permission permission = permissionRepository.findById(permissionId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Разрешение с ID " + permissionId + " не найдено"));

                RolePermission rolePermission = RolePermission.builder()
                        .role(role)
                        .permission(permission)
                        .build();
                rolePermissionRepository.save(rolePermission);
            }
        }

        log.info("Role created: {} ({})", role.getName(), role.getId());

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", role.getName());
        changes.put("description", role.getDescription());
        changes.put("permissionIds", request.getPermissionIds());
        
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.ROLE,
                role.getId(),
                role.getName(),
                null,
                changes
        );

        return toResponse(role);
    }

    public RoleResponse updateRolePermissions(UUID roleId, List<UUID> permissionIds, UUID updatedBy) {
        log.debug("Updating permissions for role: {}", roleId);

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Роль с ID " + roleId + " не найдена"));

        // Удаляем старые разрешения
        rolePermissionRepository.deleteByRoleId(roleId);

        // Добавляем новые разрешения
        if (permissionIds != null && !permissionIds.isEmpty()) {
            for (UUID permissionId : permissionIds) {
                Permission permission = permissionRepository.findById(permissionId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Разрешение с ID " + permissionId + " не найдено"));

                RolePermission rolePermission = RolePermission.builder()
                        .role(role)
                        .permission(permission)
                        .build();
                rolePermissionRepository.save(rolePermission);
            }
        }

        log.info("Permissions updated for role: {} ({})", role.getName(), roleId);

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("permissionIds", permissionIds);
        
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.ROLE,
                role.getId(),
                role.getName(),
                null,
                changes
        );

        return toResponse(role);
    }

    @Transactional(readOnly = true)
    public RoleResponse getRoleById(UUID id) {
        log.debug("Getting role by id: {}", id);
        
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Роль с ID " + id + " не найдена"));
        
        return toResponse(role);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        log.debug("Getting all roles");
        
        return roleRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private RoleResponse toResponse(Role role) {
        List<PermissionResponse> permissions = rolePermissionRepository.findByRoleId(role.getId())
                .stream()
                .map(rp -> PermissionResponse.fromEntity(rp.getPermission()))
                .collect(Collectors.toList());

        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(permissions)
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }
}
