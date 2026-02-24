package com.compo.mdm.service;

import com.compo.mdm.dto.RoleResponse;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.entity.Role;
import com.compo.mdm.entity.RoleDelegation;
import com.compo.mdm.entity.UserRoleAssignment;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.RoleDelegationRepository;
import com.compo.mdm.repository.RolePermissionRepository;
import com.compo.mdm.repository.RoleRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserRoleService {

    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RoleDelegationRepository roleDelegationRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final AuditLogService auditLogService;

    public UserRoleAssignment assignRoleToUser(UUID userId, UUID roleId, UUID assignedBy) {
        log.debug("Assigning role {} to user {}", roleId, userId);

        // Валидация
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("Пользователь с ID " + userId + " не найден");
        }

        if (!roleRepository.existsById(roleId)) {
            throw new ResourceNotFoundException("Роль с ID " + roleId + " не найдена");
        }

        if (userRoleRepository.existsByUserIdAndRoleId(userId, roleId)) {
            throw new ValidationException("Роль уже назначена пользователю");
        }

        // Создание связи
        UserRoleAssignment userRole = UserRoleAssignment.builder()
                .user(userRepository.getReferenceById(userId))
                .role(roleRepository.getReferenceById(roleId))
                .assignedAt(LocalDateTime.now())
                .assignedBy(assignedBy != null ? userRepository.getReferenceById(assignedBy) : null)
                .build();

        userRole = userRoleRepository.save(userRole);

        log.info("Role {} assigned to user {}", roleId, userId);

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("roleId", roleId);
        changes.put("assignedBy", assignedBy);
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.USER_ROLE,
                userRole.getId(),
                "Role assignment",
                null,
                changes
        );

        return userRole;
    }

    public void removeRoleFromUser(UUID userId, UUID roleId) {
        log.debug("Removing role {} from user {}", roleId, userId);

        if (!userRoleRepository.existsByUserIdAndRoleId(userId, roleId)) {
            throw new ResourceNotFoundException("Роль не назначена пользователю");
        }

        userRoleRepository.deleteByUserIdAndRoleId(userId, roleId);
        log.info("Role {} removed from user {}", roleId, userId);
    }

    @Transactional(readOnly = true)
    public List<Role> getUserRoles(UUID userId) {
        log.debug("Getting roles for user: {}", userId);

        List<Role> roles = new ArrayList<>();

        // Получить прямые роли
        List<UserRoleAssignment> userRoles = userRoleRepository.findByUserId(userId);
        for (UserRoleAssignment userRole : userRoles) {
            roles.add(userRole.getRole());
        }

        // Получить делегированные роли
        LocalDateTime now = LocalDateTime.now();
        List<RoleDelegation> delegations = roleDelegationRepository.findActiveDelegationsForUser(userId, now);
        for (RoleDelegation delegation : delegations) {
            if (delegation.isActive()) {
                roles.add(delegation.getRole());
            }
        }

        return roles;
    }

    @Transactional(readOnly = true)
    public Set<Permission> getUserPermissions(UUID userId) {
        log.debug("Getting permissions for user: {}", userId);

        Set<Permission> permissions = new HashSet<>();

        // Получить все роли пользователя (включая делегированные)
        List<Role> roles = getUserRoles(userId);

        // Получить разрешения из всех ролей
        for (Role role : roles) {
            List<com.compo.mdm.entity.RolePermission> rolePermissions =
                    rolePermissionRepository.findByRoleId(role.getId());
            for (com.compo.mdm.entity.RolePermission rolePermission : rolePermissions) {
                permissions.add(rolePermission.getPermission());
            }
        }

        return permissions;
    }

    @Transactional(readOnly = true)
    public boolean hasPermission(UUID userId, Permission.ResourceType resourceType,
                                 Permission.Action action) {
        Set<Permission> userPermissions = getUserPermissions(userId);
        String permissionName = resourceType + ":" + action;

        return userPermissions.stream()
                .anyMatch(p -> p.getName().equals(permissionName));
    }

    @Transactional(readOnly = true)
    public List<com.compo.mdm.entity.User> getUsersByRoles(List<Role> roles) {
        log.debug("Getting users with roles: {}", roles.stream().map(Role::getId).toList());
        
        if (roles.isEmpty()) {
            return Collections.emptyList();
        }
        
        List<UUID> roleIds = roles.stream().map(Role::getId).toList();
        List<UserRoleAssignment> assignments = userRoleRepository.findByRoleIdIn(roleIds);
        
        return assignments.stream()
                .map(UserRoleAssignment::getUser)
                .distinct()
                .collect(Collectors.toList());
    }
}
