package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRelationshipTypeRequest;
import com.compo.mdm.dto.RelationshipTypeResponse;
import com.compo.mdm.entity.RelationshipType;
import com.compo.mdm.entity.Role;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRoleAssignment;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.RelationshipTypeRepository;
import com.compo.mdm.repository.RoleRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.repository.UserRoleRepository;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RelationshipTypeServiceTest {

    @Mock
    private RelationshipTypeRepository relationshipTypeRepository;

    @Mock
    private UserRoleService userRoleService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @InjectMocks
    private RelationshipTypeService relationshipTypeService;

    private UUID testUserId;
    private UUID testRoleId;
    private User testUser;
    private Role adminRole;
    private Role userRole;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testRoleId = UUID.randomUUID();

        testUser = User.builder()
                .id(testUserId)
                .username("testuser")
                .email("test@example.com")
                .password("password")
                .build();

        adminRole = Role.builder()
                .id(testRoleId)
                .name("ADMIN")
                .description("Administrator role")
                .build();

        userRole = Role.builder()
                .id(UUID.randomUUID())
                .name("USER")
                .description("User role")
                .build();
    }

    @Test
    void shouldCreateRelationshipTypeSuccessfully() {
        // Arrange
        CreateRelationshipTypeRequest request = CreateRelationshipTypeRequest.builder()
                .name("Parent-Child")
                .description("Hierarchical relationship")
                .directionType(RelationshipType.DirectionType.UNIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.ONE_TO_MANY)
                .build();

        RelationshipType savedType = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name("Parent-Child")
                .description("Hierarchical relationship")
                .directionType(RelationshipType.DirectionType.UNIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.ONE_TO_MANY)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            when(userRoleService.getUserRoles(testUserId)).thenReturn(List.of(adminRole));
            when(relationshipTypeRepository.findByName("Parent-Child")).thenReturn(Optional.empty());
            when(relationshipTypeRepository.save(any(RelationshipType.class))).thenReturn(savedType);

            // Act
            RelationshipTypeResponse response = relationshipTypeService.createRelationshipType(request);

            // Assert
            assertNotNull(response);
            assertEquals("Parent-Child", response.getName());
            assertEquals(RelationshipType.DirectionType.UNIDIRECTIONAL, response.getDirectionType());
            assertEquals(RelationshipType.Cardinality.ONE_TO_MANY, response.getCardinality());
            assertTrue(response.getIsActive());
            verify(relationshipTypeRepository).save(any(RelationshipType.class));
            verify(auditLogService).logAction(any(), any(), any(), any(), any(), any());
        }
    }

    @Test
    void shouldThrowExceptionWhenNameIsEmpty() {
        // Arrange
        CreateRelationshipTypeRequest request = CreateRelationshipTypeRequest.builder()
                .name("")
                .directionType(RelationshipType.DirectionType.UNIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.ONE_TO_MANY)
                .build();

        // Act & Assert
        assertThrows(ValidationException.class, () -> {
            relationshipTypeService.createRelationshipType(request);
        });
    }

    @Test
    void shouldThrowExceptionWhenNameAlreadyExists() {
        // Arrange
        CreateRelationshipTypeRequest request = CreateRelationshipTypeRequest.builder()
                .name("Existing Type")
                .directionType(RelationshipType.DirectionType.UNIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.ONE_TO_MANY)
                .build();

        RelationshipType existingType = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name("Existing Type")
                .build();

        when(relationshipTypeRepository.findByName("Existing Type")).thenReturn(Optional.of(existingType));

        // Act & Assert
        assertThrows(ValidationException.class, () -> {
            relationshipTypeService.createRelationshipType(request);
        });
    }

    @Test
    void shouldThrowExceptionWhenUserIsNotAdmin() {
        // Arrange
        CreateRelationshipTypeRequest request = CreateRelationshipTypeRequest.builder()
                .name("New Type")
                .directionType(RelationshipType.DirectionType.UNIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.ONE_TO_MANY)
                .build();

        try (MockedStatic<SecurityUtils> securityUtilsMock = mockStatic(SecurityUtils.class)) {
            securityUtilsMock.when(SecurityUtils::getCurrentUserIdOrThrow).thenReturn(testUserId);
            when(userRoleService.getUserRoles(testUserId)).thenReturn(List.of(userRole));

            // Act & Assert
            assertThrows(ValidationException.class, () -> {
                relationshipTypeService.createRelationshipType(request);
            });
        }
    }

    @Test
    void shouldGetRelationshipTypeById() {
        // Arrange
        UUID typeId = UUID.randomUUID();
        RelationshipType type = RelationshipType.builder()
                .id(typeId)
                .name("Test Type")
                .description("Test Description")
                .directionType(RelationshipType.DirectionType.BIDIRECTIONAL)
                .cardinality(RelationshipType.Cardinality.MANY_TO_MANY)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(relationshipTypeRepository.findById(typeId)).thenReturn(Optional.of(type));

        // Act
        RelationshipTypeResponse response = relationshipTypeService.getRelationshipTypeById(typeId);

        // Assert
        assertNotNull(response);
        assertEquals(typeId, response.getId());
        assertEquals("Test Type", response.getName());
        verify(relationshipTypeRepository).findById(typeId);
    }

    @Test
    void shouldThrowExceptionWhenTypeNotFound() {
        // Arrange
        UUID typeId = UUID.randomUUID();
        when(relationshipTypeRepository.findById(typeId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> {
            relationshipTypeService.getRelationshipTypeById(typeId);
        });
    }

    @Test
    void shouldGetAllRelationshipTypes() {
        // Arrange
        RelationshipType type1 = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name("Type 1")
                .isActive(true)
                .build();

        RelationshipType type2 = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name("Type 2")
                .isActive(false)
                .build();

        when(relationshipTypeRepository.findAll()).thenReturn(List.of(type1, type2));

        // Act
        List<RelationshipTypeResponse> responses = relationshipTypeService.getAllRelationshipTypes();

        // Assert
        assertNotNull(responses);
        assertEquals(2, responses.size());
        verify(relationshipTypeRepository).findAll();
    }

    @Test
    void shouldGetActiveRelationshipTypes() {
        // Arrange
        RelationshipType activeType = RelationshipType.builder()
                .id(UUID.randomUUID())
                .name("Active Type")
                .isActive(true)
                .build();

        when(relationshipTypeRepository.findAllActive()).thenReturn(List.of(activeType));

        // Act
        List<RelationshipTypeResponse> responses = relationshipTypeService.getActiveRelationshipTypes();

        // Assert
        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertTrue(responses.get(0).getIsActive());
        verify(relationshipTypeRepository).findAllActive();
    }
}
