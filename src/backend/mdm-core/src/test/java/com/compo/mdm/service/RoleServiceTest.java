package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRoleRequest;
import com.compo.mdm.dto.RoleResponse;
import com.compo.mdm.entity.Permission;
import com.compo.mdm.entity.Role;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.PermissionRepository;
import com.compo.mdm.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("RoleService Unit Tests")
class RoleServiceTest {

    @Autowired
    private RoleService roleService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    private UUID testUserId;
    private Permission testPermission1;
    private Permission testPermission2;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        roleRepository.deleteAll();
        permissionRepository.deleteAll();

        // Создаем тестовые разрешения
        testPermission1 = Permission.builder()
                .name("MODEL:CREATE")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.CREATE)
                .build();
        testPermission1 = permissionRepository.save(testPermission1);

        testPermission2 = Permission.builder()
                .name("MODEL:READ")
                .resourceType(Permission.ResourceType.MODEL)
                .action(Permission.Action.READ)
                .build();
        testPermission2 = permissionRepository.save(testPermission2);
    }

    @Test
    @DisplayName("Должен создать роль без разрешений")
    void shouldCreateRoleWithoutPermissions() {
        // Given
        CreateRoleRequest request = CreateRoleRequest.builder()
                .name("Test Role")
                .description("Test role description")
                .permissionIds(new ArrayList<>())
                .build();

        // When
        var response = roleService.createRole(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Role");
        assertThat(response.getDescription()).isEqualTo("Test role description");
        assertThat(response.getPermissions()).isEmpty();
    }

    @Test
    @DisplayName("Должен создать роль с разрешениями")
    void shouldCreateRoleWithPermissions() {
        // Given
        List<UUID> permissionIds = List.of(testPermission1.getId(), testPermission2.getId());
        CreateRoleRequest request = CreateRoleRequest.builder()
                .name("Test Role")
                .description("Test role description")
                .permissionIds(permissionIds)
                .build();

        // When
        var response = roleService.createRole(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getPermissions()).hasSize(2);
        assertThat(response.getPermissions()).extracting("id")
                .containsExactlyInAnyOrder(testPermission1.getId(), testPermission2.getId());
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустом названии")
    void shouldThrowExceptionWhenNameIsEmpty() {
        // Given
        CreateRoleRequest request = CreateRoleRequest.builder()
                .name("")
                .build();

        // When & Then
        assertThatThrownBy(() -> roleService.createRole(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Название роли обязательно");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дубликате названия")
    void shouldThrowExceptionWhenNameDuplicate() {
        // Given
        Role existingRole = Role.builder()
                .name("Test Role")
                .description("Existing role")
                .build();
        roleRepository.save(existingRole);

        CreateRoleRequest request = CreateRoleRequest.builder()
                .name("Test Role")
                .build();

        // When & Then
        assertThatThrownBy(() -> roleService.createRole(request, testUserId))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующем разрешении")
    void shouldThrowExceptionWhenPermissionNotFound() {
        // Given
        UUID nonExistentPermissionId = UUID.randomUUID();
        CreateRoleRequest request = CreateRoleRequest.builder()
                .name("Test Role")
                .permissionIds(List.of(nonExistentPermissionId))
                .build();

        // When & Then
        assertThatThrownBy(() -> roleService.createRole(request, testUserId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("не найдено");
    }

    @Test
    @DisplayName("Должен получить роль по ID")
    void shouldGetRoleById() {
        // Given
        Role role = Role.builder()
                .name("Test Role")
                .description("Test description")
                .build();
        role = roleRepository.save(role);

        // When
        var response = roleService.getRoleById(role.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(role.getId());
        assertThat(response.getName()).isEqualTo("Test Role");
    }

    @Test
    @DisplayName("Должен получить все роли")
    void shouldGetAllRoles() {
        // Given
        Role role1 = Role.builder().name("Role 1").build();
        Role role2 = Role.builder().name("Role 2").build();
        roleRepository.save(role1);
        roleRepository.save(role2);

        // When
        List<RoleResponse> roles = roleService.getAllRoles();

        // Then
        assertThat(roles).hasSize(2);
        assertThat(roles).extracting("name")
                .containsExactlyInAnyOrder("Role 1", "Role 2");
    }

    @Test
    @DisplayName("Должен обновить разрешения роли")
    void shouldUpdateRolePermissions() {
        // Given
        Role role = Role.builder()
                .name("Test Role")
                .build();
        role = roleRepository.save(role);

        List<UUID> newPermissionIds = List.of(testPermission1.getId(), testPermission2.getId());

        // When
        var response = roleService.updateRolePermissions(role.getId(), newPermissionIds, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getPermissions()).hasSize(2);
    }
}
