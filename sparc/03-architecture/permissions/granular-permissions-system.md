# Архитектура: Гранулярная система прав доступа

## Связь с предыдущими фазами

- **Спецификация**: `sparc/01-specification/permissions/granular-permissions-system.md`
- **Псевдокод**: `sparc/02-pseudocode/permissions/granular-permissions-system.md`
- **Фаза**: Architecture Phase
- **Статус**: В разработке

---

## Обзор архитектуры

Система прав доступа состоит из следующих компонентов:

1. **Database Layer** - таблицы для хранения прав, ролей и связей
2. **Entity Layer** - JPA сущности
3. **Repository Layer** - доступ к данным
4. **Service Layer** - бизнес-логика проверки прав
5. **Security Layer** - интеграция с Spring Security
6. **Controller Layer** - REST API
7. **Cache Layer** - кэширование разрешений

---

## Схема базы данных

### Таблица: permissions

```sql
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    resource_type VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT permissions_resource_action_unique UNIQUE (resource_type, action)
);

CREATE INDEX idx_permissions_resource_type ON permissions(resource_type);
CREATE INDEX idx_permissions_action ON permissions(action);
```

**Описание:**
- Хранит все возможные разрешения в системе
- Уникальность по комбинации (resource_type, action)
- Примеры: "MODEL:CREATE", "RECORD:UPDATE", "TAXONOMY:DELETE"

---

### Таблица: roles

```sql
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_roles_name ON roles(name);
```

**Описание:**
- Хранит роли в системе
- Предустановленные роли: ADMIN, DATA_OWNER, DATA_STEWARD, DATA_VIEWER, USER

---

### Таблица: role_permissions

```sql
CREATE TABLE role_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT role_permissions_unique UNIQUE (role_id, permission_id)
);

CREATE INDEX idx_role_permissions_role ON role_permissions(role_id);
CREATE INDEX idx_role_permissions_permission ON role_permissions(permission_id);
```

**Описание:**
- Связь многие-ко-многим между ролями и разрешениями
- Один роль может иметь множество разрешений
- Одно разрешение может быть в нескольких ролях

---

### Таблица: user_roles

```sql
CREATE TABLE user_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by UUID REFERENCES users(id),
    CONSTRAINT user_roles_unique UNIQUE (user_id, role_id)
);

CREATE INDEX idx_user_roles_user ON user_roles(user_id);
CREATE INDEX idx_user_roles_role ON user_roles(role_id);
```

**Описание:**
- Связь многие-ко-многим между пользователями и ролями
- Пользователь может иметь несколько ролей
- Отслеживается, кто назначил роль и когда

---

### Таблица: model_permissions

```sql
CREATE TABLE model_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permissions JSONB NOT NULL, -- массив разрешений: ["RECORD:READ", "RECORD:UPDATE"]
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT model_permissions_unique UNIQUE (model_id, role_id)
);

CREATE INDEX idx_model_permissions_model ON model_permissions(model_id);
CREATE INDEX idx_model_permissions_role ON model_permissions(role_id);
CREATE INDEX idx_model_permissions_permissions ON model_permissions USING GIN (permissions);
```

**Описание:**
- Права доступа на уровне конкретных моделей
- Переопределяет общие права роли для конкретной модели
- JSONB для хранения массива разрешений (PostgreSQL) или TEXT (H2)

---

### Таблица: role_delegations

```sql
CREATE TABLE role_delegations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    delegator_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    delegatee_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    start_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP,
    CONSTRAINT role_delegations_dates_check CHECK (end_date > start_date)
);

CREATE INDEX idx_role_delegations_delegator ON role_delegations(delegator_id);
CREATE INDEX idx_role_delegations_delegatee ON role_delegations(delegatee_id);
CREATE INDEX idx_role_delegations_role ON role_delegations(role_id);
CREATE INDEX idx_role_delegations_dates ON role_delegations(start_date, end_date);
```

**Описание:**
- Временное делегирование ролей между пользователями
- Проверка срока действия при каждом запросе
- Возможность отзыва (revoked_at)

---

## Entity Layer

### Permission Entity

```java
@Entity
@Table(name = "permissions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"resource_type", "action"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 50)
    private ResourceType resourceType;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Action action;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    public enum ResourceType {
        MODEL, RECORD, TAXONOMY, HIERARCHY, USER, DATA_SOURCE, 
        DATA_MAPPING, WORKFLOW, AUDIT_LOG
    }
    
    public enum Action {
        CREATE, READ, UPDATE, DELETE, APPROVE, EXPORT, IMPORT
    }
}
```

---

### Role Entity

```java
@Entity
@Table(name = "roles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

---

### RolePermission Entity

```java
@Entity
@Table(name = "role_permissions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"role_id", "permission_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RolePermission {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
```

---

### UserRole Entity

```java
@Entity
@Table(name = "user_roles", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "role_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRole {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
    
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private User assignedBy;
}
```

---

### ModelPermission Entity

```java
@Entity
@Table(name = "model_permissions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"model_id", "role_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelPermission {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    @Convert(converter = StringListConverter.class)
    private List<String> permissions; // ["RECORD:READ", "RECORD:UPDATE"]
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

---

### RoleDelegation Entity

```java
@Entity
@Table(name = "role_delegations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleDelegation {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delegator_id", nullable = false)
    private User delegator;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delegatee_id", nullable = false)
    private User delegatee;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
    
    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;
    
    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;
    
    public boolean isActive() {
        LocalDateTime now = LocalDateTime.now();
        return now.isAfter(startDate) && now.isBefore(endDate) && revokedAt == null;
    }
}
```

---

## Repository Layer

### PermissionRepository

```java
@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {
    Optional<Permission> findByName(String name);
    List<Permission> findByResourceType(Permission.ResourceType resourceType);
    Optional<Permission> findByResourceTypeAndAction(
        Permission.ResourceType resourceType, 
        Permission.Action action
    );
}
```

### RoleRepository

```java
@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByName(String name);
    boolean existsByName(String name);
}
```

### RolePermissionRepository

```java
@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {
    List<RolePermission> findByRoleId(UUID roleId);
    void deleteByRoleId(UUID roleId);
    boolean existsByRoleIdAndPermissionId(UUID roleId, UUID permissionId);
}
```

### UserRoleRepository

```java
@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {
    List<UserRole> findByUserId(UUID userId);
    List<UserRole> findByRoleId(UUID roleId);
    boolean existsByUserIdAndRoleId(UUID userId, UUID roleId);
    void deleteByUserIdAndRoleId(UUID userId, UUID roleId);
    
    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId")
    List<UserRole> findUserRolesWithDetails(@Param("userId") UUID userId);
}
```

### ModelPermissionRepository

```java
@Repository
public interface ModelPermissionRepository extends JpaRepository<ModelPermission, UUID> {
    List<ModelPermission> findByModelId(UUID modelId);
    List<ModelPermission> findByRoleId(UUID roleId);
    Optional<ModelPermission> findByModelIdAndRoleId(UUID modelId, UUID roleId);
}
```

### RoleDelegationRepository

```java
@Repository
public interface RoleDelegationRepository extends JpaRepository<RoleDelegation, UUID> {
    @Query("SELECT rd FROM RoleDelegation rd WHERE rd.delegatee.id = :userId " +
           "AND rd.startDate <= :now AND rd.endDate >= :now AND rd.revokedAt IS NULL")
    List<RoleDelegation> findActiveDelegationsForUser(
        @Param("userId") UUID userId, 
        @Param("now") LocalDateTime now
    );
    
    @Query("SELECT rd FROM RoleDelegation rd WHERE rd.delegator.id = :userId")
    List<RoleDelegation> findByDelegatorId(@Param("userId") UUID userId);
}
```

---

## Service Layer

### PermissionService

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionService {
    private final PermissionRepository permissionRepository;
    
    public Permission createPermission(CreatePermissionRequest request) {
        // Создание разрешения
    }
    
    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }
    
    public Optional<Permission> getPermissionById(UUID id) {
        return permissionRepository.findById(id);
    }
    
    public boolean checkPermission(UUID userId, ResourceType resourceType, 
                                   Action action, UUID resourceId) {
        // Проверка прав пользователя
    }
}
```

### RoleService

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class RoleService {
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final AuditLogService auditLogService;
    
    public Role createRole(CreateRoleRequest request, UUID createdBy) {
        // Создание роли с разрешениями
    }
    
    public Role updateRolePermissions(UUID roleId, List<UUID> permissionIds, UUID updatedBy) {
        // Обновление разрешений роли
    }
    
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }
    
    public Optional<Role> getRoleById(UUID id) {
        return roleRepository.findById(id);
    }
}
```

### UserRoleService

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class UserRoleService {
    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionCacheService permissionCacheService;
    private final AuditLogService auditLogService;
    
    public UserRole assignRoleToUser(UUID userId, UUID roleId, UUID assignedBy) {
        // Назначение роли пользователю
    }
    
    public void removeRoleFromUser(UUID userId, UUID roleId) {
        // Удаление роли у пользователя
    }
    
    public List<Role> getUserRoles(UUID userId) {
        // Получение всех ролей пользователя (включая делегированные)
    }
    
    public Set<Permission> getUserPermissions(UUID userId) {
        // Получение всех разрешений пользователя
    }
}
```

### RoleDelegationService

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class RoleDelegationService {
    private final RoleDelegationRepository roleDelegationRepository;
    private final UserRoleRepository userRoleRepository;
    private final PermissionCacheService permissionCacheService;
    private final AuditLogService auditLogService;
    
    public RoleDelegation delegateRole(CreateRoleDelegationRequest request, UUID delegatorId) {
        // Делегирование роли
    }
    
    public void revokeDelegation(UUID delegationId, UUID revokedBy) {
        // Отзыв делегирования
    }
    
    public List<RoleDelegation> getActiveDelegationsForUser(UUID userId) {
        // Получение активных делегирований
    }
    
    private boolean hasCircularDelegation(UUID delegatorId, UUID delegateeId, UUID roleId) {
        // Проверка на циклическое делегирование
    }
}
```

### ModelPermissionService

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class ModelPermissionService {
    private final ModelPermissionRepository modelPermissionRepository;
    private final ModelRepository modelRepository;
    private final RoleRepository roleRepository;
    private final PermissionCacheService permissionCacheService;
    private final AuditLogService auditLogService;
    
    public ModelPermission setModelPermissions(UUID modelId, UUID roleId, 
                                               List<String> permissions, UUID setBy) {
        // Настройка прав на уровне модели
    }
    
    public List<ModelPermission> getModelPermissions(UUID modelId) {
        return modelPermissionRepository.findByModelId(modelId);
    }
}
```

### PermissionCacheService

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionCacheService {
    private final CacheManager cacheManager;
    private static final String USER_PERMISSIONS_CACHE = "userPermissions";
    
    @Cacheable(value = USER_PERMISSIONS_CACHE, key = "#userId")
    public Set<Permission> getUserPermissions(UUID userId) {
        // Получение разрешений с кэшированием
    }
    
    @CacheEvict(value = USER_PERMISSIONS_CACHE, key = "#userId")
    public void invalidateUserPermissions(UUID userId) {
        // Инвалидация кэша
    }
}
```

---

## Security Layer

### PermissionEvaluator (Spring Security)

```java
@Component
@RequiredArgsConstructor
public class CustomPermissionEvaluator implements PermissionEvaluator {
    private final PermissionService permissionService;
    
    @Override
    public boolean hasPermission(Authentication authentication, 
                                  Object targetDomainObject, 
                                  Object permission) {
        UUID userId = getUserId(authentication);
        // Проверка прав
        return permissionService.checkPermission(
            userId, 
            (ResourceType) targetDomainObject, 
            (Action) permission, 
            null
        );
    }
    
    @Override
    public boolean hasPermission(Authentication authentication, 
                                  Serializable targetId, 
                                  String targetType, 
                                  Object permission) {
        UUID userId = getUserId(authentication);
        return permissionService.checkPermission(
            userId,
            ResourceType.valueOf(targetType),
            Action.valueOf(permission.toString()),
            (UUID) targetId
        );
    }
}
```

### @PreAuthorize аннотации

```java
@PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
public ModelResponse getModelById(UUID modelId) {
    // ...
}

@PreAuthorize("hasPermission(#modelId, 'MODEL', 'UPDATE')")
public ModelResponse updateModel(UUID modelId, UpdateModelRequest request) {
    // ...
}
```

---

## Controller Layer

### PermissionController

```java
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class PermissionController {
    private final PermissionService permissionService;
    
    @PostMapping
    public ResponseEntity<PermissionResponse> createPermission(
        @RequestBody CreatePermissionRequest request
    ) {
        // Создание разрешения
    }
    
    @GetMapping
    public ResponseEntity<List<PermissionResponse>> getAllPermissions() {
        // Получение всех разрешений
    }
}
```

### RoleController

```java
@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoleController {
    private final RoleService roleService;
    
    @PostMapping
    public ResponseEntity<RoleResponse> createRole(
        @RequestBody CreateRoleRequest request
    ) {
        // Создание роли
    }
    
    @PutMapping("/{id}/permissions")
    public ResponseEntity<RoleResponse> updateRolePermissions(
        @PathVariable UUID id,
        @RequestBody UpdateRolePermissionsRequest request
    ) {
        // Обновление разрешений роли
    }
}
```

---

## Интеграция с существующей системой

### Обновление SecurityConfig

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    // Добавить PermissionEvaluator
    @Bean
    public PermissionEvaluator permissionEvaluator() {
        return new CustomPermissionEvaluator(permissionService);
    }
}
```

### Обновление существующих контроллеров

Добавить `@PreAuthorize` аннотации к существующим методам:

```java
@PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
public ModelResponse getModelById(UUID modelId) { ... }
```

---

## Миграция данных

### Flyway Migration V10

```sql
-- V10__Create_permissions_system.sql
-- Создание таблиц для системы прав доступа
-- (см. схему базы данных выше)

-- Предустановленные разрешения
INSERT INTO permissions (name, resource_type, action, description) VALUES
('MODEL:CREATE', 'MODEL', 'CREATE', 'Создание моделей данных'),
('MODEL:READ', 'MODEL', 'READ', 'Чтение моделей данных'),
('MODEL:UPDATE', 'MODEL', 'UPDATE', 'Изменение моделей данных'),
('MODEL:DELETE', 'MODEL', 'DELETE', 'Удаление моделей данных'),
-- ... и т.д.
```

---

## Тестирование

### Unit Tests
- `PermissionServiceTest`
- `RoleServiceTest`
- `UserRoleServiceTest`
- `RoleDelegationServiceTest`
- `ModelPermissionServiceTest`

### Integration Tests
- `PermissionControllerTest`
- `RoleControllerTest`
- `SecurityIntegrationTest`

---

## Следующие шаги

После завершения Architecture Phase:
1. Создать Flyway миграцию V10
2. Создать Entity классы
3. Создать Repository интерфейсы
4. Начать Refinement Phase (TDD)
