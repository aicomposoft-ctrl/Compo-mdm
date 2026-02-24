package com.compo.mdm.service;

import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.ModelPermission;
import com.compo.mdm.entity.Role;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.ModelPermissionRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RoleRepository;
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
@DisplayName("ModelPermissionService Unit Tests")
class ModelPermissionServiceTest {

    @Autowired
    private ModelPermissionService modelPermissionService;

    @Autowired
    private ModelPermissionRepository modelPermissionRepository;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private RoleRepository roleRepository;

    private UUID testUserId;
    private Model testModel;
    private Role testRole;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        modelPermissionRepository.deleteAll();
        modelRepository.deleteAll();
        roleRepository.deleteAll();

        // Создаем тестовую модель
        testModel = Model.builder()
                .name("Test Model")
                .description("Test model description")
                .version(1)
                .build();
        testModel = modelRepository.save(testModel);

        // Создаем тестовую роль
        testRole = Role.builder()
                .name("Test Role")
                .description("Test role")
                .build();
        testRole = roleRepository.save(testRole);
    }

    @Test
    @DisplayName("Должен настроить права для модели")
    void shouldSetModelPermissions() {
        // Given
        List<String> permissions = List.of("RECORD:READ", "RECORD:UPDATE");

        // When
        var response = modelPermissionService.setModelPermissions(
                testModel.getId(),
                testRole.getId(),
                permissions,
                testUserId
        );

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getModel().getId()).isEqualTo(testModel.getId());
        assertThat(response.getRole().getId()).isEqualTo(testRole.getId());
        assertThat(response.getPermissions()).hasSize(2);
        assertThat(response.getPermissions()).containsExactlyInAnyOrder("RECORD:READ", "RECORD:UPDATE");
    }

    @Test
    @DisplayName("Должен обновить существующие права для модели")
    void shouldUpdateExistingModelPermissions() {
        // Given
        ModelPermission existing = ModelPermission.builder()
                .model(testModel)
                .role(testRole)
                .permissions(List.of("RECORD:READ"))
                .build();
        modelPermissionRepository.save(existing);

        List<String> newPermissions = List.of("RECORD:READ", "RECORD:UPDATE", "RECORD:DELETE");

        // When
        var response = modelPermissionService.setModelPermissions(
                testModel.getId(),
                testRole.getId(),
                newPermissions,
                testUserId
        );

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getPermissions()).hasSize(3);
        assertThat(response.getPermissions()).containsExactlyInAnyOrder(
                "RECORD:READ", "RECORD:UPDATE", "RECORD:DELETE"
        );
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующей модели")
    void shouldThrowExceptionForNonExistentModel() {
        // Given
        UUID nonExistentModelId = UUID.randomUUID();
        List<String> permissions = List.of("RECORD:READ");

        // When & Then
        assertThatThrownBy(() -> modelPermissionService.setModelPermissions(
                nonExistentModelId,
                testRole.getId(),
                permissions,
                testUserId
        )).isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("не найдена");
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующей роли")
    void shouldThrowExceptionForNonExistentRole() {
        // Given
        UUID nonExistentRoleId = UUID.randomUUID();
        List<String> permissions = List.of("RECORD:READ");

        // When & Then
        assertThatThrownBy(() -> modelPermissionService.setModelPermissions(
                testModel.getId(),
                nonExistentRoleId,
                permissions,
                testUserId
        )).isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("не найдена");
    }

    @Test
    @DisplayName("Должен получить права для модели")
    void shouldGetModelPermissions() {
        // Given
        ModelPermission permission1 = ModelPermission.builder()
                .model(testModel)
                .role(testRole)
                .permissions(List.of("RECORD:READ", "RECORD:UPDATE"))
                .build();
        modelPermissionRepository.save(permission1);

        Role role2 = Role.builder().name("Role 2").build();
        role2 = roleRepository.save(role2);
        ModelPermission permission2 = ModelPermission.builder()
                .model(testModel)
                .role(role2)
                .permissions(List.of("RECORD:READ"))
                .build();
        modelPermissionRepository.save(permission2);

        // When
        List<ModelPermission> permissions = modelPermissionService.getModelPermissions(testModel.getId());

        // Then
        assertThat(permissions).hasSize(2);
    }

    @Test
    @DisplayName("Должен удалить права для модели")
    void shouldDeleteModelPermissions() {
        // Given
        ModelPermission permission = ModelPermission.builder()
                .model(testModel)
                .role(testRole)
                .permissions(List.of("RECORD:READ"))
                .build();
        permission = modelPermissionRepository.save(permission);

        // When
        modelPermissionService.deleteModelPermissions(testModel.getId(), testRole.getId());

        // Then
        assertThat(modelPermissionRepository.findByModelIdAndRoleId(
                testModel.getId(), testRole.getId())).isEmpty();
    }
}
