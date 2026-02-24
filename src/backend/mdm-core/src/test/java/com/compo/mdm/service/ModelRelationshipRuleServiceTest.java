package com.compo.mdm.service;

import com.compo.mdm.dto.CreateModelRelationshipRuleRequest;
import com.compo.mdm.dto.ModelRelationshipRuleResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.compo.mdm.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("ModelRelationshipRuleService Unit Tests")
class ModelRelationshipRuleServiceTest {

    @Autowired
    private ModelRelationshipRuleService modelRelationshipRuleService;

    @Autowired
    private ModelRelationshipRuleRepository modelRelationshipRuleRepository;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private RelationshipTypeRepository relationshipTypeRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @MockBean
    private PermissionService permissionService;

    private Model testModel1;
    private Model testModel2;
    private RelationshipType testRelationshipType;
    private User testUser;
    private Role testRole;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        modelRelationshipRuleRepository.deleteAll();
        relationshipTypeRepository.deleteAll();
        modelRepository.deleteAll();
        userRoleRepository.deleteAll();
        roleRepository.deleteAll();
        userRepository.deleteAll();

        testUserId = UUID.randomUUID();

        // Создаем тестового пользователя
        testUser = User.builder()
                .id(testUserId)
                .username("testuser")
                .email("test@example.com")
                .password(passwordEncoder.encode("password"))
                .role(UserRole.ADMIN)
                .enabled(true)
                .build();
        testUser = userRepository.save(testUser);

        // Создаем тестовую роль
        testRole = Role.builder()
                .id(UUID.randomUUID())
                .name("ADMIN")
                .description("Administrator role")
                .build();
        testRole = roleRepository.save(testRole);

        // Назначаем роль пользователю
        UserRoleAssignment userRoleAssignment = UserRoleAssignment.builder()
                .id(UUID.randomUUID())
                .user(testUser)
                .role(testRole)
                .assignedAt(java.time.LocalDateTime.now())
                .assignedBy(testUser)
                .build();
        userRoleRepository.save(userRoleAssignment);

        // Настраиваем SecurityContext
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                testUser.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Создаем тестовые модели
        testModel1 = Model.builder()
                .id(UUID.randomUUID())
                .name("Model 1")
                .description("Test Model 1")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel1 = modelRepository.save(testModel1);

        testModel2 = Model.builder()
                .id(UUID.randomUUID())
                .name("Model 2")
                .description("Test Model 2")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel2 = modelRepository.save(testModel2);

        // Создаем тестовый тип связи
        testRelationshipType = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name("Parent-Child")
                .description("Hierarchical relationship")
                .directionType(RelationshipType.DirectionType.UNIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.ONE_TO_MANY)
                .isActive(true)
                .build();
        testRelationshipType = relationshipTypeRepository.save(testRelationshipType);
    }

    @Test
    @DisplayName("Должен создать правило для моделей")
    void shouldCreateModelRelationshipRule() {
        // Given
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        CreateModelRelationshipRuleRequest request = CreateModelRelationshipRuleRequest.builder()
                .sourceModelId(testModel1.getId())
                .targetModelId(testModel2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .allowed(true)
                .maxConnections(10)
                .build();

        // When
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            ModelRelationshipRuleResponse response = modelRelationshipRuleService.createRule(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isNotNull();
            assertThat(response.getSourceModelId()).isEqualTo(testModel1.getId());
            assertThat(response.getTargetModelId()).isEqualTo(testModel2.getId());
            assertThat(response.getRelationshipTypeId()).isEqualTo(testRelationshipType.getId());
            assertThat(response.getAllowed()).isTrue();
            assertThat(response.getMaxConnections()).isEqualTo(10);
        }
    }

    @Test
    @DisplayName("Должен выбросить исключение для несуществующей модели")
    void shouldThrowExceptionForNonExistentModel() {
        // Given
        UUID nonExistentModelId = UUID.randomUUID();
        CreateModelRelationshipRuleRequest request = CreateModelRelationshipRuleRequest.builder()
                .sourceModelId(nonExistentModelId)
                .targetModelId(testModel2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .allowed(true)
                .build();

        // When & Then
        assertThatThrownBy(() -> modelRelationshipRuleService.createRule(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Source model not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дублировании правила")
    void shouldThrowExceptionForDuplicateRule() {
        // Given - создаем первое правило
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        CreateModelRelationshipRuleRequest request1 = CreateModelRelationshipRuleRequest.builder()
                .sourceModelId(testModel1.getId())
                .targetModelId(testModel2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .allowed(true)
                .build();
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            modelRelationshipRuleService.createRule(request1);
        }

        // When & Then - пытаемся создать дубликат
        CreateModelRelationshipRuleRequest request2 = CreateModelRelationshipRuleRequest.builder()
                .sourceModelId(testModel1.getId())
                .targetModelId(testModel2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .allowed(false)
                .build();

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            assertThatThrownBy(() -> modelRelationshipRuleService.createRule(request2))
                    .isInstanceOf(ValidationException.class)
                    .hasMessageContaining("Rule for this combination already exists");
        }
    }

    @Test
    @DisplayName("Должен получить правило по ID")
    void shouldGetModelRelationshipRuleById() {
        // Given - создаем правило
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        CreateModelRelationshipRuleRequest createRequest = CreateModelRelationshipRuleRequest.builder()
                .sourceModelId(testModel1.getId())
                .targetModelId(testModel2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .allowed(true)
                .build();
        ModelRelationshipRuleResponse created;
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            created = modelRelationshipRuleService.createRule(createRequest);
        }

        // When
        ModelRelationshipRuleResponse response = modelRelationshipRuleService.getRuleById(created.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(created.getId());
        assertThat(response.getSourceModelId()).isEqualTo(testModel1.getId());
        assertThat(response.getTargetModelId()).isEqualTo(testModel2.getId());
    }

    @Test
    @DisplayName("Должен получить все правила для модели")
    void shouldGetRulesByModelId() {
        // Given - создаем правило
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        CreateModelRelationshipRuleRequest request = CreateModelRelationshipRuleRequest.builder()
                .sourceModelId(testModel1.getId())
                .targetModelId(testModel2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .allowed(true)
                .build();
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            modelRelationshipRuleService.createRule(request);
        }

        // When
        var rules = modelRelationshipRuleService.getRulesByModelId(testModel1.getId());

        // Then
        assertThat(rules).isNotNull();
        assertThat(rules.size()).isGreaterThanOrEqualTo(1);
    }
}
