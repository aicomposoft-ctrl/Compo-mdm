package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRelationshipRequest;
import com.compo.mdm.dto.RelationshipResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("RelationshipService Unit Tests")
class RelationshipServiceTest {

    @Autowired
    private RelationshipService relationshipService;

    @Autowired
    private RelationshipRepository relationshipRepository;

    @Autowired
    private RelationshipTypeRepository relationshipTypeRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private ModelRelationshipRuleRepository modelRelationshipRuleRepository;

    @MockBean
    private PermissionService permissionService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private Model testModel1;
    private Model testModel2;
    private com.compo.mdm.entity.Record testRecord1;
    private com.compo.mdm.entity.Record testRecord2;
    private RelationshipType testRelationshipType;
    private User testUser;
    private Role testRole;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        relationshipRepository.deleteAll();
        modelRelationshipRuleRepository.deleteAll();
        relationshipTypeRepository.deleteAll();
        recordRepository.deleteAll();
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

        // Создаем тестовые записи
        Map<String, Object> recordData1 = new HashMap<>();
        recordData1.put("name", "Record 1");
        try {
            testRecord1 = com.compo.mdm.entity.Record.builder()
                    .id(UUID.randomUUID())
                    .model(testModel1)
                    .data(objectMapper.writeValueAsString(recordData1))
                    .version(1)
                    .status("active")
                    .createdBy(testUserId)
                    .build();
            testRecord1 = recordRepository.save(testRecord1);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create test record 1", e);
        }

        Map<String, Object> recordData2 = new HashMap<>();
        recordData2.put("name", "Record 2");
        try {
            testRecord2 = com.compo.mdm.entity.Record.builder()
                    .id(UUID.randomUUID())
                    .model(testModel2)
                    .data(objectMapper.writeValueAsString(recordData2))
                    .version(1)
                    .status("active")
                    .createdBy(testUserId)
                    .build();
            testRecord2 = recordRepository.save(testRecord2);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create test record 2", e);
        }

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
    @DisplayName("Должен создать связь между записями")
    void shouldCreateRelationship() {
        // Given
        CreateRelationshipRequest request = CreateRelationshipRequest.builder()
                .sourceRecordId(testRecord1.getId())
                .targetRecordId(testRecord2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .direction(Relationship.Direction.FORWARD)
                .build();

        // When
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            RelationshipResponse response = relationshipService.createRelationship(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isNotNull();
            assertThat(response.getSourceRecordId()).isEqualTo(testRecord1.getId());
            assertThat(response.getTargetRecordId()).isEqualTo(testRecord2.getId());
            assertThat(response.getRelationshipType().getId()).isEqualTo(testRelationshipType.getId());
        }
    }

    @Test
    @DisplayName("Должен выбросить исключение при одинаковых source и target записях")
    void shouldThrowExceptionWhenSourceEqualsTarget() {
        // Given
        CreateRelationshipRequest request = CreateRelationshipRequest.builder()
                .sourceRecordId(testRecord1.getId())
                .targetRecordId(testRecord1.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .build();

        // When & Then
        assertThatThrownBy(() -> relationshipService.createRelationship(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Source and target records cannot be the same");
    }

    @Test
    @DisplayName("Должен выбросить исключение для несуществующей записи")
    void shouldThrowExceptionForNonExistentRecord() {
        // Given
        UUID nonExistentRecordId = UUID.randomUUID();
        CreateRelationshipRequest request = CreateRelationshipRequest.builder()
                .sourceRecordId(nonExistentRecordId)
                .targetRecordId(testRecord2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .build();

        // When & Then
        assertThatThrownBy(() -> relationshipService.createRelationship(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Source record not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение для неактивного типа связи")
    void shouldThrowExceptionForInactiveRelationshipType() {
        // Given - деактивируем тип связи
        testRelationshipType.setIsActive(false);
        relationshipTypeRepository.save(testRelationshipType);

        CreateRelationshipRequest request = CreateRelationshipRequest.builder()
                .sourceRecordId(testRecord1.getId())
                .targetRecordId(testRecord2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .build();

        // When & Then
        assertThatThrownBy(() -> relationshipService.createRelationship(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Relationship type is not active");
    }

    @Test
    @DisplayName("Должен получить связь по ID")
    void shouldGetRelationshipById() {
        // Given - создаем связь
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        CreateRelationshipRequest createRequest = CreateRelationshipRequest.builder()
                .sourceRecordId(testRecord1.getId())
                .targetRecordId(testRecord2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .build();
        RelationshipResponse created;
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            created = relationshipService.createRelationship(createRequest);
        }

        // When
        RelationshipResponse response = relationshipService.getRelationshipById(created.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(created.getId());
        assertThat(response.getSourceRecordId()).isEqualTo(testRecord1.getId());
        assertThat(response.getTargetRecordId()).isEqualTo(testRecord2.getId());
    }

    @Test
    @DisplayName("Должен получить все связи для записи")
    void shouldGetRelationshipsByRecordId() {
        // Given - создаем несколько связей
        when(permissionService.checkPermission(any(UUID.class), any(Permission.ResourceType.class), any(Permission.Action.class), any())).thenReturn(true);
        CreateRelationshipRequest request1 = CreateRelationshipRequest.builder()
                .sourceRecordId(testRecord1.getId())
                .targetRecordId(testRecord2.getId())
                .relationshipTypeId(testRelationshipType.getId())
                .direction(Relationship.Direction.FORWARD)
                .build();
        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            relationshipService.createRelationship(request1);
        }

        // When
        var relationships = relationshipService.getRelationshipsByRecordId(testRecord1.getId());

        // Then
        assertThat(relationships).isNotNull();
        assertThat(relationships.size()).isGreaterThanOrEqualTo(1);
    }
}
