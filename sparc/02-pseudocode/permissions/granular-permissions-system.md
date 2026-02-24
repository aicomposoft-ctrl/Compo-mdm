# Псевдокод: Гранулярная система прав доступа

## Связь со спецификацией

- **Спецификация**: `sparc/01-specification/permissions/granular-permissions-system.md`
- **Фаза**: Pseudocode Phase
- **Статус**: В разработке

---

## Алгоритм 1: Проверка прав доступа пользователя

```
ALGORITHM: checkUserPermission(userId, resourceType, action, resourceId)

INPUT:
    userId: UUID - ID пользователя
    resourceType: String - тип ресурса (MODEL, RECORD, TAXONOMY, etc.)
    action: String - действие (CREATE, READ, UPDATE, DELETE, APPROVE)
    resourceId: UUID (optional) - ID конкретного ресурса (для прав на уровне модели)

OUTPUT:
    Boolean - true если доступ разрешен, false если запрещен

BEGIN
    // Шаг 1: Получить все роли пользователя (включая делегированные)
    userRoles = getUserRoles(userId)
    
    // Шаг 2: Получить все разрешения из ролей
    userPermissions = EMPTY_SET
    
    FOR EACH role IN userRoles:
        // Проверить срок действия делегирования (если роль делегирована)
        IF role.isDelegated:
            IF NOW() < role.delegationStartDate OR NOW() > role.delegationEndDate:
                CONTINUE // Пропустить истекшее делегирование
        
        // Получить разрешения роли
        rolePermissions = getRolePermissions(role.id)
        userPermissions = userPermissions UNION rolePermissions
    
    // Шаг 3: Проверить общее разрешение
    generalPermission = resourceType + ":" + action
    IF generalPermission IN userPermissions:
        // Есть общее разрешение, но нужно проверить права на уровне модели
        
        // Шаг 4: Если указан resourceId и это модель, проверить права на уровне модели
        IF resourceId IS NOT NULL AND resourceType == "MODEL":
            modelPermissions = getModelPermissions(resourceId, userId)
            
            // Если для модели настроены права, они имеют приоритет
            IF modelPermissions IS NOT EMPTY:
                // Проверить, есть ли право для этой модели
                IF generalPermission NOT IN modelPermissions:
                    RETURN FALSE // Право запрещено на уровне модели
                ELSE:
                    RETURN TRUE // Право разрешено на уровне модели
        
        // Шаг 5: Если это запись, проверить права для модели записи
        IF resourceType == "RECORD" AND resourceId IS NOT NULL:
            record = getRecord(resourceId)
            modelId = record.modelId
            
            // Проверить права для модели
            modelPermissions = getModelPermissions(modelId, userId)
            IF modelPermissions IS NOT EMPTY:
                IF generalPermission NOT IN modelPermissions:
                    RETURN FALSE
        
        RETURN TRUE // Общее разрешение есть, доступ разрешен
    
    ELSE:
        RETURN FALSE // Нет общего разрешения, доступ запрещен
END ALGORITHM
```

---

## Алгоритм 2: Получение всех разрешений пользователя

```
ALGORITHM: getAllUserPermissions(userId)

INPUT:
    userId: UUID - ID пользователя

OUTPUT:
    Set<Permission> - множество всех разрешений пользователя

BEGIN
    permissions = EMPTY_SET
    
    // Получить все роли пользователя
    userRoles = getUserRoles(userId)
    
    FOR EACH role IN userRoles:
        // Проверить срок действия делегирования
        IF role.isDelegated:
            IF NOW() < role.delegationStartDate OR NOW() > role.delegationEndDate:
                CONTINUE
        
        // Получить разрешения роли
        rolePermissions = getRolePermissions(role.id)
        permissions = permissions UNION rolePermissions
    
    // Получить права на уровне моделей
    modelPermissions = getModelPermissionsForUser(userId)
    permissions = permissions UNION modelPermissions
    
    RETURN permissions
END ALGORITHM
```

---

## Алгоритм 3: Создание роли с разрешениями

```
ALGORITHM: createRoleWithPermissions(roleName, description, permissionIds)

INPUT:
    roleName: String - название роли
    description: String - описание роли
    permissionIds: List<UUID> - список ID разрешений

OUTPUT:
    Role - созданная роль

BEGIN
    // Валидация
    IF roleName IS EMPTY:
        THROW ValidationException("Название роли обязательно")
    
    IF roleExists(roleName):
        THROW ValidationException("Роль с таким названием уже существует")
    
    // Создать роль
    role = Role(
        name: roleName,
        description: description,
        createdAt: NOW()
    )
    role = saveRole(role)
    
    // Назначить разрешения
    FOR EACH permissionId IN permissionIds:
        permission = getPermission(permissionId)
        IF permission IS NULL:
            THROW ResourceNotFoundException("Разрешение не найдено")
        
        rolePermission = RolePermission(
            roleId: role.id,
            permissionId: permissionId
        )
        saveRolePermission(rolePermission)
    
    // Логирование
    logAuditAction(
        action: "CREATE",
        entityType: "ROLE",
        entityId: role.id,
        changes: {"name": roleName, "permissions": permissionIds}
    )
    
    RETURN role
END ALGORITHM
```

---

## Алгоритм 4: Назначение роли пользователю

```
ALGORITHM: assignRoleToUser(userId, roleId)

INPUT:
    userId: UUID - ID пользователя
    roleId: UUID - ID роли

OUTPUT:
    UserRole - связь пользователя и роли

BEGIN
    // Валидация
    user = getUser(userId)
    IF user IS NULL:
        THROW ResourceNotFoundException("Пользователь не найден")
    
    role = getRole(roleId)
    IF role IS NULL:
        THROW ResourceNotFoundException("Роль не найдена")
    
    // Проверить, не назначена ли уже роль
    IF userHasRole(userId, roleId):
        THROW ValidationException("Роль уже назначена пользователю")
    
    // Создать связь
    userRole = UserRole(
        userId: userId,
        roleId: roleId,
        assignedAt: NOW(),
        assignedBy: getCurrentUserId()
    )
    userRole = saveUserRole(userRole)
    
    // Инвалидировать кэш разрешений пользователя
    invalidateUserPermissionsCache(userId)
    
    // Логирование
    logAuditAction(
        action: "ASSIGN_ROLE",
        entityType: "USER",
        entityId: userId,
        changes: {"roleId": roleId, "roleName": role.name}
    )
    
    RETURN userRole
END ALGORITHM
```

---

## Алгоритм 5: Делегирование роли

```
ALGORITHM: delegateRole(delegatorId, delegateeId, roleId, startDate, endDate)

INPUT:
    delegatorId: UUID - ID пользователя, который делегирует
    delegateeId: UUID - ID пользователя, которому делегируется
    roleId: UUID - ID роли для делегирования
    startDate: DateTime - дата начала делегирования
    endDate: DateTime - дата окончания делегирования

OUTPUT:
    RoleDelegation - делегирование роли

BEGIN
    // Валидация
    delegator = getUser(delegatorId)
    delegatee = getUser(delegateeId)
    role = getRole(roleId)
    
    IF delegator IS NULL OR delegatee IS NULL OR role IS NULL:
        THROW ResourceNotFoundException("Пользователь или роль не найдены")
    
    // Проверить, что делегирующий имеет эту роль
    IF NOT userHasRole(delegatorId, roleId):
        THROW ValidationException("Пользователь не имеет роли для делегирования")
    
    // Проверить даты
    IF endDate <= startDate:
        THROW ValidationException("Дата окончания должна быть позже даты начала")
    
    IF startDate < NOW():
        THROW ValidationException("Дата начала не может быть в прошлом")
    
    // Проверить на циклическое делегирование
    IF hasCircularDelegation(delegatorId, delegateeId, roleId):
        THROW ValidationException("Обнаружено циклическое делегирование")
    
    // Создать делегирование
    delegation = RoleDelegation(
        delegatorId: delegatorId,
        delegateeId: delegateeId,
        roleId: roleId,
        startDate: startDate,
        endDate: endDate,
        createdAt: NOW()
    )
    delegation = saveRoleDelegation(delegation)
    
    // Инвалидировать кэш разрешений
    invalidateUserPermissionsCache(delegateeId)
    
    // Логирование
    logAuditAction(
        action: "DELEGATE_ROLE",
        entityType: "ROLE_DELEGATION",
        entityId: delegation.id,
        changes: {
            "delegatorId": delegatorId,
            "delegateeId": delegateeId,
            "roleId": roleId,
            "startDate": startDate,
            "endDate": endDate
        }
    )
    
    RETURN delegation
END ALGORITHM
```

---

## Алгоритм 6: Настройка прав на уровне модели

```
ALGORITHM: setModelPermissions(modelId, roleId, permissions)

INPUT:
    modelId: UUID - ID модели
    roleId: UUID - ID роли
    permissions: List<String> - список разрешений (например, ["RECORD:READ", "RECORD:UPDATE"])

OUTPUT:
    ModelPermission - права на уровне модели

BEGIN
    // Валидация
    model = getModel(modelId)
    IF model IS NULL:
        THROW ResourceNotFoundException("Модель не найдена")
    
    role = getRole(roleId)
    IF role IS NULL:
        THROW ResourceNotFoundException("Роль не найдена")
    
    // Валидировать разрешения
    FOR EACH permission IN permissions:
        IF NOT isValidPermission(permission):
            THROW ValidationException("Некорректное разрешение: " + permission)
    
    // Создать или обновить права на уровне модели
    existingPermission = getModelPermission(modelId, roleId)
    
    IF existingPermission IS NOT NULL:
        // Обновить существующие права
        existingPermission.permissions = permissions
        existingPermission.updatedAt = NOW()
        modelPermission = saveModelPermission(existingPermission)
    ELSE:
        // Создать новые права
        modelPermission = ModelPermission(
            modelId: modelId,
            roleId: roleId,
            permissions: permissions,
            createdAt: NOW()
        )
        modelPermission = saveModelPermission(modelPermission)
    
    // Инвалидировать кэш для всех пользователей с этой ролью
    usersWithRole = getUsersWithRole(roleId)
    FOR EACH user IN usersWithRole:
        invalidateUserPermissionsCache(user.id)
    
    // Логирование
    logAuditAction(
        action: "SET_MODEL_PERMISSIONS",
        entityType: "MODEL_PERMISSION",
        entityId: modelPermission.id,
        changes: {
            "modelId": modelId,
            "roleId": roleId,
            "permissions": permissions
        }
    )
    
    RETURN modelPermission
END ALGORITHM
```

---

## Алгоритм 7: Проверка циклического делегирования

```
ALGORITHM: hasCircularDelegation(delegatorId, delegateeId, roleId)

INPUT:
    delegatorId: UUID - ID пользователя, который делегирует
    delegateeId: UUID - ID пользователя, которому делегируется
    roleId: UUID - ID роли

OUTPUT:
    Boolean - true если обнаружено циклическое делегирование

BEGIN
    // Получить все активные делегирования для этой роли
    activeDelegations = getActiveRoleDelegations(roleId)
    
    // Построить граф делегирований
    delegationGraph = BUILD_GRAPH(activeDelegations)
    
    // Проверить, создаст ли новое делегирование цикл
    // Если delegatee уже делегировал эту роль кому-то, кто в цепочке ведет к delegator
    visited = EMPTY_SET
    queue = NEW_QUEUE()
    queue.ENQUEUE(delegateeId)
    visited.ADD(delegateeId)
    
    WHILE queue IS NOT EMPTY:
        currentUserId = queue.DEQUEUE()
        
        // Найти всех, кому currentUserId делегировал эту роль
        delegations = getDelegationsByDelegator(currentUserId, roleId)
        
        FOR EACH delegation IN delegations:
            IF delegation.delegateeId == delegatorId:
                RETURN TRUE // Обнаружен цикл!
            
            IF delegation.delegateeId NOT IN visited:
                visited.ADD(delegation.delegateeId)
                queue.ENQUEUE(delegation.delegateeId)
    
    RETURN FALSE // Цикл не обнаружен
END ALGORITHM
```

---

## Алгоритм 8: Кэширование разрешений пользователя

```
ALGORITHM: getCachedUserPermissions(userId)

INPUT:
    userId: UUID - ID пользователя

OUTPUT:
    Set<Permission> - кэшированные разрешения пользователя

BEGIN
    // Попытаться получить из кэша
    cacheKey = "user_permissions:" + userId
    cachedPermissions = cache.GET(cacheKey)
    
    IF cachedPermissions IS NOT NULL:
        RETURN cachedPermissions
    
    // Если нет в кэше, вычислить и сохранить
    permissions = getAllUserPermissions(userId)
    
    // Сохранить в кэш на 5 минут
    cache.SET(cacheKey, permissions, TTL: 300 seconds)
    
    RETURN permissions
END ALGORITHM

ALGORITHM: invalidateUserPermissionsCache(userId)

INPUT:
    userId: UUID - ID пользователя

BEGIN
    cacheKey = "user_permissions:" + userId
    cache.DELETE(cacheKey)
END ALGORITHM
```

---

## Алгоритм 9: Интеграция с Spring Security

```
ALGORITHM: checkPermissionInSecurityContext(resourceType, action, resourceId)

INPUT:
    resourceType: String - тип ресурса
    action: String - действие
    resourceId: UUID (optional) - ID ресурса

OUTPUT:
    Boolean - true если доступ разрешен

BEGIN
    // Получить текущего пользователя из SecurityContext
    authentication = SecurityContext.getAuthentication()
    
    IF authentication IS NULL OR NOT authentication.isAuthenticated():
        RETURN FALSE
    
    userId = authentication.getDetails().userId
    
    // Проверить права через PermissionService
    hasPermission = permissionService.checkPermission(
        userId: userId,
        resourceType: resourceType,
        action: action,
        resourceId: resourceId
    )
    
    RETURN hasPermission
END ALGORITHM
```

---

## Структуры данных

### Permission
```
STRUCTURE Permission:
    id: UUID
    name: String (например, "MODEL:CREATE")
    resourceType: String (MODEL, RECORD, TAXONOMY, etc.)
    action: String (CREATE, READ, UPDATE, DELETE, APPROVE)
    description: String
    createdAt: DateTime
END STRUCTURE
```

### Role
```
STRUCTURE Role:
    id: UUID
    name: String
    description: String
    createdAt: DateTime
    updatedAt: DateTime
END STRUCTURE
```

### RolePermission
```
STRUCTURE RolePermission:
    id: UUID
    roleId: UUID
    permissionId: UUID
    createdAt: DateTime
END STRUCTURE
```

### UserRole
```
STRUCTURE UserRole:
    id: UUID
    userId: UUID
    roleId: UUID
    assignedAt: DateTime
    assignedBy: UUID
END STRUCTURE
```

### ModelPermission
```
STRUCTURE ModelPermission:
    id: UUID
    modelId: UUID
    roleId: UUID
    permissions: JSON (список разрешений)
    createdAt: DateTime
    updatedAt: DateTime
END STRUCTURE
```

### RoleDelegation
```
STRUCTURE RoleDelegation:
    id: UUID
    delegatorId: UUID
    delegateeId: UUID
    roleId: UUID
    startDate: DateTime
    endDate: DateTime
    createdAt: DateTime
    revokedAt: DateTime (nullable)
END STRUCTURE
```

---

## Оптимизации

1. **Кэширование разрешений**: Разрешения пользователя кэшируются на 5 минут
2. **Batch проверка**: При проверке нескольких прав за один запрос - использовать batch
3. **Индексы БД**: Индексы на (userId, roleId), (roleId, permissionId), (modelId, roleId)
4. **Lazy loading**: Разрешения загружаются только при необходимости

---

## Обработка ошибок

- **403 Forbidden**: Пользователь не имеет необходимых прав
- **404 Not Found**: Роль, разрешение или пользователь не найдены
- **400 Bad Request**: Некорректные данные (циклическое делегирование, неверные даты)
- **409 Conflict**: Роль уже назначена, разрешение уже существует
