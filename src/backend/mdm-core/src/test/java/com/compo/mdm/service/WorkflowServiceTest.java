package com.compo.mdm.service;

import com.compo.mdm.dto.CreateWorkflowRequest;
import com.compo.mdm.dto.WorkflowResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("WorkflowService Unit Tests")
class WorkflowServiceTest {

    @Autowired
    private WorkflowService workflowService;

    @Autowired
    private WorkflowRepository workflowRepository;

    @Autowired
    private WorkflowStepRepository workflowStepRepository;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private Model testModel;
    private Role testRole;
    private User testUser;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        workflowStepRepository.deleteAll();
        workflowRepository.deleteAll();
        modelRepository.deleteAll();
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

        // Настраиваем SecurityContext
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                testUser.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Создаем тестовую модель
        testModel = Model.builder()
                .id(UUID.randomUUID())
                .name("Test Model")
                .description("Test Description")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel = modelRepository.save(testModel);

        // Создаем тестовую роль
        testRole = Role.builder()
                .id(UUID.randomUUID())
                .name("Test Role")
                .description("Test role for workflow")
                .build();
        testRole = roleRepository.save(testRole);
    }

    @Test
    @DisplayName("Должен создать workflow с шагами")
    void shouldCreateWorkflowWithSteps() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setDescription("Test Description");
        request.setModelId(testModel.getId());
        
        CreateWorkflowRequest.WorkflowStepRequest step1 = new CreateWorkflowRequest.WorkflowStepRequest();
        step1.setOrder(1);
        step1.setRoleId(testRole.getId());
        step1.setActionType(WorkflowStep.ActionType.UPDATE);
        step1.setIsRequired(true);
        
        CreateWorkflowRequest.WorkflowStepRequest step2 = new CreateWorkflowRequest.WorkflowStepRequest();
        step2.setOrder(2);
        step2.setRoleId(testRole.getId());
        step2.setActionType(WorkflowStep.ActionType.UPDATE);
        step2.setIsRequired(true);
        
        request.setSteps(List.of(step1, step2));

        // When
        WorkflowResponse response = workflowService.createWorkflow(testModel.getId(), request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Workflow");
        assertThat(response.getModelId()).isEqualTo(testModel.getId());
        assertThat(response.getStatus()).isEqualTo(Workflow.Status.INACTIVE);
        assertThat(response.getSteps()).hasSize(2);
        assertThat(response.getSteps().get(0).getStepOrder()).isEqualTo(1);
        assertThat(response.getSteps().get(1).getStepOrder()).isEqualTo(2);
    }

    @Test
    @DisplayName("Должен выбросить исключение при создании workflow для несуществующей модели")
    void shouldThrowExceptionForNonExistentModel() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setModelId(UUID.randomUUID());
        
        CreateWorkflowRequest.WorkflowStepRequest step = new CreateWorkflowRequest.WorkflowStepRequest();
        step.setOrder(1);
        step.setRoleId(testRole.getId());
        step.setActionType(WorkflowStep.ActionType.UPDATE);
        request.setSteps(List.of(step));

        // When & Then
        assertThatThrownBy(() -> workflowService.createWorkflow(request.getModelId(), request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Model not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение при дублирующемся названии workflow")
    void shouldThrowExceptionForDuplicateName() {
        // Given
        Workflow existingWorkflow = Workflow.builder()
                .id(UUID.randomUUID())
                .name("Existing Workflow")
                .model(testModel)
                .status(Workflow.Status.INACTIVE)
                .createdBy(testUser)
                .build();
        workflowRepository.save(existingWorkflow);

        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Existing Workflow");
        request.setModelId(testModel.getId());
        
        CreateWorkflowRequest.WorkflowStepRequest step = new CreateWorkflowRequest.WorkflowStepRequest();
        step.setOrder(1);
        step.setRoleId(testRole.getId());
        step.setActionType(WorkflowStep.ActionType.UPDATE);
        request.setSteps(List.of(step));

        // When & Then
        assertThatThrownBy(() -> workflowService.createWorkflow(testModel.getId(), request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("Должен выбросить исключение при создании workflow без шагов")
    void shouldThrowExceptionForEmptySteps() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setModelId(testModel.getId());
        request.setSteps(List.of());

        // When & Then
        assertThatThrownBy(() -> workflowService.createWorkflow(testModel.getId(), request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("at least one step");
    }

    @Test
    @DisplayName("Должен выбросить исключение при несуществующей роли в шаге")
    void shouldThrowExceptionForNonExistentRole() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setModelId(testModel.getId());
        
        CreateWorkflowRequest.WorkflowStepRequest step = new CreateWorkflowRequest.WorkflowStepRequest();
        step.setOrder(1);
        step.setRoleId(UUID.randomUUID()); // Несуществующая роль
        step.setActionType(WorkflowStep.ActionType.UPDATE);
        request.setSteps(List.of(step));

        // When & Then
        assertThatThrownBy(() -> workflowService.createWorkflow(testModel.getId(), request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Role not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение при непоследовательном порядке шагов")
    void shouldThrowExceptionForNonSequentialSteps() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setModelId(testModel.getId());
        
        CreateWorkflowRequest.WorkflowStepRequest step1 = new CreateWorkflowRequest.WorkflowStepRequest();
        step1.setOrder(1);
        step1.setRoleId(testRole.getId());
        step1.setActionType(WorkflowStep.ActionType.UPDATE);
        
        CreateWorkflowRequest.WorkflowStepRequest step2 = new CreateWorkflowRequest.WorkflowStepRequest();
        step2.setOrder(3); // Пропущен шаг 2
        step2.setRoleId(testRole.getId());
        step2.setActionType(WorkflowStep.ActionType.UPDATE);
        
        request.setSteps(List.of(step1, step2));

        // When & Then
        assertThatThrownBy(() -> workflowService.createWorkflow(testModel.getId(), request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("sequential");
    }

    @Test
    @DisplayName("Должен получить workflow по ID")
    void shouldGetWorkflowById() {
        // Given
        Workflow workflow = Workflow.builder()
                .id(UUID.randomUUID())
                .name("Test Workflow")
                .model(testModel)
                .status(Workflow.Status.INACTIVE)
                .createdBy(testUser)
                .build();
        workflow = workflowRepository.save(workflow);

        // When
        WorkflowResponse response = workflowService.getWorkflowById(workflow.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(workflow.getId());
        assertThat(response.getName()).isEqualTo("Test Workflow");
    }

    @Test
    @DisplayName("Должен выбросить исключение при получении несуществующего workflow")
    void shouldThrowExceptionForNonExistentWorkflow() {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When & Then
        assertThatThrownBy(() -> workflowService.getWorkflowById(nonExistentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Workflow not found");
    }

    @Test
    @DisplayName("Должен получить список workflow для модели")
    void shouldGetWorkflowsByModelId() {
        // Given
        CreateWorkflowRequest request1 = new CreateWorkflowRequest();
        request1.setName("Workflow 1");
        request1.setModelId(testModel.getId());
        CreateWorkflowRequest.WorkflowStepRequest step1 = new CreateWorkflowRequest.WorkflowStepRequest();
        step1.setOrder(1);
        step1.setRoleId(testRole.getId());
        step1.setActionType(WorkflowStep.ActionType.UPDATE);
        request1.setSteps(List.of(step1));
        workflowService.createWorkflow(testModel.getId(), request1);

        CreateWorkflowRequest request2 = new CreateWorkflowRequest();
        request2.setName("Workflow 2");
        request2.setModelId(testModel.getId());
        CreateWorkflowRequest.WorkflowStepRequest step2 = new CreateWorkflowRequest.WorkflowStepRequest();
        step2.setOrder(1);
        step2.setRoleId(testRole.getId());
        step2.setActionType(WorkflowStep.ActionType.UPDATE);
        request2.setSteps(List.of(step2));
        workflowService.createWorkflow(testModel.getId(), request2);

        // When
        List<WorkflowResponse> workflows = workflowService.getWorkflowsByModelId(testModel.getId());

        // Then
        assertThat(workflows).hasSize(2);
        assertThat(workflows).extracting(WorkflowResponse::getName)
                .containsExactlyInAnyOrder("Workflow 1", "Workflow 2");
    }

    @Test
    @DisplayName("Должен активировать workflow")
    void shouldActivateWorkflow() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setModelId(testModel.getId());
        CreateWorkflowRequest.WorkflowStepRequest step = new CreateWorkflowRequest.WorkflowStepRequest();
        step.setOrder(1);
        step.setRoleId(testRole.getId());
        step.setActionType(WorkflowStep.ActionType.UPDATE);
        request.setSteps(List.of(step));
        WorkflowResponse created = workflowService.createWorkflow(testModel.getId(), request);

        // When
        WorkflowResponse activated = workflowService.activateWorkflow(created.getId());

        // Then
        assertThat(activated.getStatus()).isEqualTo(Workflow.Status.ACTIVE);
    }

    @Test
    @DisplayName("Должен деактивировать workflow")
    void shouldDeactivateWorkflow() {
        // Given
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setName("Test Workflow");
        request.setModelId(testModel.getId());
        CreateWorkflowRequest.WorkflowStepRequest step = new CreateWorkflowRequest.WorkflowStepRequest();
        step.setOrder(1);
        step.setRoleId(testRole.getId());
        step.setActionType(WorkflowStep.ActionType.UPDATE);
        request.setSteps(List.of(step));
        WorkflowResponse created = workflowService.createWorkflow(testModel.getId(), request);
        workflowService.activateWorkflow(created.getId());

        // When
        WorkflowResponse deactivated = workflowService.deactivateWorkflow(created.getId());

        // Then
        assertThat(deactivated.getStatus()).isEqualTo(Workflow.Status.INACTIVE);
    }

    @Test
    @DisplayName("Должен выбросить исключение при активации несуществующего workflow")
    void shouldThrowExceptionWhenActivatingNonExistentWorkflow() {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When & Then
        assertThatThrownBy(() -> workflowService.activateWorkflow(nonExistentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Workflow not found");
    }
}
