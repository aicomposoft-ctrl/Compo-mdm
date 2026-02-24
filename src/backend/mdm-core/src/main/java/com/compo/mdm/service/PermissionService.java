package com.compo.mdm.service;

import com.compo.mdm.dto.CreatePermissionRequest;
import com.compo.mdm.dto.PermissionResponse;
import com.compo.mdm.entity.ModelPermission;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.entity.Record;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.ModelPermissionRepository;
import com.compo.mdm.repository.PermissionRepository;
import com.compo.mdm.repository.RecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PermissionService {

    private final PermissionRepository permissionRepository;
    private final UserRoleService userRoleService;
    private final ModelPermissionService modelPermissionService;
    private final ModelPermissionRepository modelPermissionRepository;
    private final RecordRepository recordRepository;

    public PermissionResponse createPermission(CreatePermissionRequest request) {
        log.debug("Creating permission: {}", request.getName());

        // Валидация
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Название разрешения обязательно");
        }

        // Проверка на дубликат названия
        if (permissionRepository.findByName(request.getName()).isPresent()) {
            throw new ValidationException("Разрешение с названием '" + request.getName() + "' уже существует");
        }

        // Проверка на дубликат комбинации resource_type и action
        if (permissionRepository.findByResourceTypeAndAction(
                request.getResourceType(), request.getAction()).isPresent()) {
            throw new ValidationException(
                    "Разрешение с комбинацией resource_type='" + request.getResourceType() +
                            "' и action='" + request.getAction() + "' уже существует");
        }

        // Создание разрешения
        Permission permission = Permission.builder()
                .name(request.getName())
                .resourceType(request.getResourceType())
                .action(request.getAction())
                .description(request.getDescription())
                .build();

        permission = permissionRepository.save(permission);
        log.info("Permission created: {} ({})", permission.getName(), permission.getId());

        return PermissionResponse.fromEntity(permission);
    }

    @Transactional(readOnly = true)
    public PermissionResponse getPermissionById(UUID id) {
        log.debug("Getting permission by id: {}", id);
        
        Permission permission = permissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Разрешение с ID " + id + " не найдено"));
        
        return PermissionResponse.fromEntity(permission);
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> getAllPermissions() {
        log.debug("Getting all permissions");
        
        return permissionRepository.findAll().stream()
                .map(PermissionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> getPermissionsByResourceType(Permission.ResourceType resourceType) {
        log.debug("Getting permissions by resource type: {}", resourceType);
        
        return permissionRepository.findByResourceType(resourceType).stream()
                .map(PermissionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public boolean checkPermission(UUID userId, Permission.ResourceType resourceType,
                                   Permission.Action action, UUID resourceId) {
        log.debug("Checking permission for user {}: {}:{} on resource {}", 
                userId, resourceType, action, resourceId);
        
        String permissionName = resourceType + ":" + action;
        
        // Проверка прав на уровне модели (если resourceId указан и это RECORD)
        if (resourceId != null && resourceType == Permission.ResourceType.RECORD) {
            // Получить модель записи
            Record record = recordRepository.findById(resourceId).orElse(null);
            if (record != null && record.getModel() != null) {
                UUID modelId = record.getModel().getId();
                
                // Получить роли пользователя
                List<com.compo.mdm.entity.Role> userRoles = userRoleService.getUserRoles(userId);
                
                // Проверить права на уровне модели для каждой роли
                AtomicBoolean hasModelPermission = new AtomicBoolean(false);
                AtomicBoolean modelHasPermissions = new AtomicBoolean(false);
                
                for (com.compo.mdm.entity.Role role : userRoles) {
                    modelPermissionRepository
                            .findByModelIdAndRoleId(modelId, role.getId())
                            .ifPresent(modelPermission -> {
                                modelHasPermissions.set(true);
                                if (modelPermission.getPermissions().contains(permissionName)) {
                                    hasModelPermission.set(true);
                                }
                            });
                }
                
                // Если для модели настроены права, они имеют приоритет
                if (modelHasPermissions.get()) {
                    return hasModelPermission.get();
                }
            }
        }
        
        // Проверка общего разрешения
        return userRoleService.hasPermission(userId, resourceType, action);
    }
}
