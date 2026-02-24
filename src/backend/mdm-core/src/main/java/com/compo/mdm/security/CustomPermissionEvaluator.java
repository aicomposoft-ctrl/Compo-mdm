package com.compo.mdm.security;

import com.compo.mdm.entity.Permission;
import com.compo.mdm.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CustomPermissionEvaluator implements PermissionEvaluator {

    private final PermissionService permissionService;

    @Override
    public boolean hasPermission(Authentication authentication,
                                  Object targetDomainObject,
                                  Object permission) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        UUID userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            return false;
        }

        try {
            Permission.ResourceType resourceType = targetDomainObject instanceof Permission.ResourceType
                    ? (Permission.ResourceType) targetDomainObject
                    : Permission.ResourceType.valueOf(targetDomainObject.toString());
            Permission.Action action = permission instanceof Permission.Action
                    ? (Permission.Action) permission
                    : Permission.Action.valueOf(permission.toString());
            return permissionService.checkPermission(userId, resourceType, action, null);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public boolean hasPermission(Authentication authentication,
                                  Serializable targetId,
                                  String targetType,
                                  Object permission) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        UUID userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            return false;
        }

        try {
            Permission.ResourceType resourceType = Permission.ResourceType.valueOf(targetType);
            Permission.Action action = Permission.Action.valueOf(permission.toString());
            UUID resourceId = (UUID) targetId;

            return permissionService.checkPermission(userId, resourceType, action, resourceId);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
