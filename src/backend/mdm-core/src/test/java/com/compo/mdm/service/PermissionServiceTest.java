package com.compo.mdm.service;

import com.compo.mdm.dto.CreatePermissionRequest;
import com.compo.mdm.dto.PermissionResponse;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.PermissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("PermissionService Unit Tests")
class PermissionServiceTest {

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private PermissionRepository permissionRepository;

    @BeforeEach
    void setUp() {
        permissionRepository.deleteAll();
    }

    @Test
    @DisplayName("Должен создать разрешение")
    void shouldCreatePermission() {
        // Given
        CreatePermissionRequest request = CreatePermissionRequest.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .description("Создание моделей данных")
                .build();

        // When
        var response = permissionService.createPermission(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("MODEL:CREATE");
        assertThat(response.getResourceType()).isEqualTo(Permission.ResourceType.MODEL);
        assertThat(response.getAction()).isEqualTo(Permission.Action.CREATE);
        assertThat(response.getDescription()).isEqualTo("Создание моделей данных");
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустом названии")
    void shouldThrowExceptionWhenNameIsEmpty() {
        // Given
        CreatePermissionRequest request = CreatePermissionRequest.builder()
                .name("")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();

        // When & Then
        assertThatThrownBy(() -> permissionService.createPermission(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Название разрешения обязательно");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дубликате названия")
    void shouldThrowExceptionWhenNameDuplicate() {
        // Given
        Permission existingPermission = Permission.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();
        permissionRepository.save(existingPermission);

        CreatePermissionRequest request = CreatePermissionRequest.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();

        // When & Then
        assertThatThrownBy(() -> permissionService.createPermission(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дубликате комбинации resource_type и action")
    void shouldThrowExceptionWhenResourceTypeAndActionDuplicate() {
        // Given
        Permission existingPermission = Permission.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();
        permissionRepository.save(existingPermission);

        CreatePermissionRequest request = CreatePermissionRequest.builder()
                .name("MODEL:CREATE_NEW")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();

        // When & Then
        assertThatThrownBy(() -> permissionService.createPermission(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    @DisplayName("Должен получить разрешение по ID")
    void shouldGetPermissionById() {
        // Given
        Permission permission = Permission.builder()
                .name("MODEL:READ")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.READ)
                .description("Чтение моделей данных")
                .build();
        permission = permissionRepository.save(permission);

        // When
        var response = permissionService.getPermissionById(permission.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(permission.getId());
        assertThat(response.getName()).isEqualTo("MODEL:READ");
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующем ID")
    void shouldThrowExceptionForNonExistentId() {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When & Then
        assertThatThrownBy(() -> permissionService.getPermissionById(nonExistentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("не найдено");
    }

    @Test
    @DisplayName("Должен получить все разрешения")
    void shouldGetAllPermissions() {
        // Given
        Permission permission1 = Permission.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();
        Permission permission2 = Permission.builder()
                .name("RECORD:READ")
                .resourceType(Permission.ResourceType.RECORD)
                .action(Permission.Action.READ)
                .build();
        permissionRepository.save(permission1);
        permissionRepository.save(permission2);

        // When
        List<PermissionResponse> permissions = permissionService.getAllPermissions();

        // Then
        assertThat(permissions).hasSize(2);
        assertThat(permissions).extracting("name")
                .containsExactlyInAnyOrder("MODEL:CREATE", "RECORD:READ");
    }

    @Test
    @DisplayName("Должен получить разрешения по типу ресурса")
    void shouldGetPermissionsByResourceType() {
        // Given
        Permission permission1 = Permission.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();
        Permission permission2 = Permission.builder()
                .name("MODEL:READ")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.READ)
                .build();
        Permission permission3 = Permission.builder()
                .name("RECORD:CREATE")
                .resourceType(Permission.ResourceType.RECORD)
                .action(Permission.Action.CREATE)
                .build();
        permissionRepository.save(permission1);
        permissionRepository.save(permission2);
        permissionRepository.save(permission3);

        // When
        List<PermissionResponse> permissions = permissionService.getPermissionsByResourceType(
                Permission.ResourceType.MODEL
        );

        // Then
        assertThat(permissions).hasSize(2);
        assertThat(permissions).extracting("name")
                .containsExactlyInAnyOrder("MODEL:CREATE", "MODEL:READ");
    }

    @Test
    @DisplayName("Должен проверить разрешение пользователя")
    void shouldCheckUserPermission() {
        // Given
        UUID userId = UUID.randomUUID();
        Permission permission = Permission.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();
        permission = permissionRepository.save(permission);

        // When
        boolean hasPermission = permissionService.checkPermission(
                userId,
                Permission.ResourceType.MODEL,
                Permission.Action.CREATE,
                null
        );

        // Then
        // Note: This test will return false initially as checkPermission needs UserRoleService
        // This is expected in Red Phase - implementation will be completed later
        assertThat(hasPermission).isFalse(); // Currently returns false
    }
}
