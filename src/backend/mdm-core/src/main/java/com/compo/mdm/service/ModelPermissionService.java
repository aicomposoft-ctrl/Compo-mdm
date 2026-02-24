package com.compo.mdm.service;

import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.ModelPermission;
import com.compo.mdm.entity.Role;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.repository.ModelPermissionRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ModelPermissionService {

    private final ModelPermissionRepository modelPermissionRepository;
    private final ModelRepository modelRepository;
    private final RoleRepository roleRepository;
    private final AuditLogService auditLogService;

    public ModelPermission setModelPermissions(UUID modelId, UUID roleId,
                                               List<String> permissions, UUID setBy) {
        log.debug("Setting permissions for model {} and role {}", modelId, roleId);

        // Валидация
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Роль с ID " + roleId + " не найдена"));

        // Валидация разрешений
        if (permissions != null) {
            for (String permission : permissions) {
                if (permission == null || permission.trim().isEmpty()) {
                    throw new com.compo.mdm.exception.ValidationException(
                            "Некорректное разрешение: разрешение не может быть пустым");
                }
                // Проверка формата: должно быть "RESOURCE_TYPE:ACTION"
                if (!permission.contains(":")) {
                    throw new com.compo.mdm.exception.ValidationException(
                            "Некорректное разрешение: '" + permission + "'. Ожидается формат 'RESOURCE_TYPE:ACTION'");
                }
            }
        }

        // Создать или обновить права
        ModelPermission modelPermission = modelPermissionRepository
                .findByModelIdAndRoleId(modelId, roleId)
                .orElse(null);

        if (modelPermission != null) {
            // Обновить существующие права
            modelPermission.setPermissions(permissions != null ? permissions : List.of());
            modelPermission = modelPermissionRepository.save(modelPermission);
        } else {
            // Создать новые права
            modelPermission = ModelPermission.builder()
                    .model(model)
                    .role(role)
                    .permissions(permissions != null ? permissions : List.of())
                    .build();
            modelPermission = modelPermissionRepository.save(modelPermission);
        }

        log.info("Permissions set for model {} and role {}: {}", modelId, roleId, permissions);

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("roleId", roleId);
        changes.put("permissions", permissions);
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.MODEL_PERMISSION,
                modelPermission.getId(),
                "Model permissions",
                modelId,
                changes
        );

        return modelPermission;
    }

    @Transactional(readOnly = true)
    public List<ModelPermission> getModelPermissions(UUID modelId) {
        log.debug("Getting permissions for model: {}", modelId);
        return modelPermissionRepository.findByModelId(modelId);
    }

    public void deleteModelPermissions(UUID modelId, UUID roleId) {
        log.debug("Deleting permissions for model {} and role {}", modelId, roleId);

        ModelPermission modelPermission = modelPermissionRepository
                .findByModelIdAndRoleId(modelId, roleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Права для модели " + modelId + " и роли " + roleId + " не найдены"));

        modelPermissionRepository.delete(modelPermission);
        log.info("Permissions deleted for model {} and role {}", modelId, roleId);
    }
}
