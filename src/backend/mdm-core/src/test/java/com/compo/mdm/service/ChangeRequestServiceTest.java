package com.compo.mdm.service;

import com.compo.mdm.dto.ChangeRequestResponse;
import com.compo.mdm.dto.SubmitChangeRequestRequest;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("ChangeRequestService Unit Tests")
class ChangeRequestServiceTest {

    @Autowired
    private ChangeRequestService changeRequestService;

    @Autowired
    private ChangeRequestRepository changeRequestRepository;

    @Autowired
    private WorkflowInstanceRepository workflowInstanceRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private WorkflowRepository workflowRepository;

    @Autowired
    private WorkflowStepRepository workflowStepRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private Model testModel;
    private com.compo.mdm.entity.Record testRecord;
    private Workflow testWorkflow;
    private Role testRole;
    private User testUser;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        workflowInstanceRepository.deleteAll();
        changeRequestRepository.deleteAll();
        recordRepository.deleteAll();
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
                .role(UserRole.USER)
                .enabled(true)
                .build();
        testUser = userRepository.save(testUser);

        // Настраиваем SecurityContext
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                testUser.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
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

        // Создаем тестовую запись
        Map<String, Object> recordData = new HashMap<>();
        recordData.put("name", "Test Record");
        recordData.put("value", 100);

        try {
            testRecord = com.compo.mdm.entity.Record.builder()
                    .id(UUID.randomUUID())
                    .model(testModel)
                    .data(objectMapper.writeValueAsString(recordData))
                    .version(1)
                    .status("active")
                    .createdBy(testUserId)
                    .build();
            testRecord = recordRepository.save(testRecord);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create test record", e);
        }

        // Создаем тестовую роль
        testRole = Role.builder()
                .id(UUID.randomUUID())
                .name("Approver Role")
                .description("Role for approval")
                .build();
        testRole = roleRepository.save(testRole);

        // Создаем тестовый workflow
        testWorkflow = Workflow.builder()
                .id(UUID.randomUUID())
                .name("Test Workflow")
                .model(testModel)
                .status(Workflow.Status.ACTIVE)
                .createdBy(testUser)
                .build();
        testWorkflow = workflowRepository.save(testWorkflow);

        // Создаем шаг workflow
        WorkflowStep step = WorkflowStep.builder()
                .id(UUID.randomUUID())
                .workflow(testWorkflow)
                .stepOrder(1)
                .role(testRole)
                .actionType(WorkflowStep.ActionType.UPDATE)
                .isRequired(true)
                .build();
        workflowStepRepository.save(step);
    }

    @Test
    @DisplayName("Должен создать запрос на изменение и запустить workflow")
    void shouldSubmitForApproval() {
        // Given
        SubmitChangeRequestRequest request = new SubmitChangeRequestRequest();
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", "Updated Record");
        changes.put("value", 200);
        request.setChanges(changes);
        request.setReason("Need to update record data");

        // When
        ChangeRequestResponse response = changeRequestService.submitForApproval(
                testRecord.getId(), request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getRecordId()).isEqualTo(testRecord.getId());
        assertThat(response.getReason()).isEqualTo("Need to update record data");
        assertThat(response.getStatus()).isEqualTo(ChangeRequest.Status.IN_PROGRESS);
        assertThat(response.getWorkflowInstanceId()).isNotNull();
    }

    @Test
    @DisplayName("Должен выбросить исключение для несуществующей записи")
    void shouldThrowExceptionForNonExistentRecord() {
        // Given
        UUID nonExistentRecordId = UUID.randomUUID();
        SubmitChangeRequestRequest request = new SubmitChangeRequestRequest();
        request.setChanges(Map.of("name", "Updated"));
        request.setReason("Test reason");

        // When & Then
        assertThatThrownBy(() -> changeRequestService.submitForApproval(nonExistentRecordId, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Record not found");
    }

    @Test
    @DisplayName("Должен выбросить исключение при отсутствии активного workflow")
    void shouldThrowExceptionWhenNoActiveWorkflow() {
        // Given - деактивируем workflow
        testWorkflow.setStatus(Workflow.Status.INACTIVE);
        workflowRepository.save(testWorkflow);

        SubmitChangeRequestRequest request = new SubmitChangeRequestRequest();
        request.setChanges(Map.of("name", "Updated"));
        request.setReason("Test reason");

        // When & Then
        assertThatThrownBy(() -> changeRequestService.submitForApproval(testRecord.getId(), request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("No active workflow");
    }

    @Test
    @DisplayName("Должен выбросить исключение при пустой причине")
    void shouldThrowExceptionForEmptyReason() {
        // Given
        SubmitChangeRequestRequest request = new SubmitChangeRequestRequest();
        request.setChanges(Map.of("name", "Updated"));
        request.setReason("");

        // When & Then
        assertThatThrownBy(() -> changeRequestService.submitForApproval(testRecord.getId(), request))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("Должен выбросить исключение при уже активном workflow для записи")
    void shouldThrowExceptionForActiveWorkflowInstance() {
        // Given - создаем активный workflow instance
        ChangeRequest existingRequest = ChangeRequest.builder()
                .id(UUID.randomUUID())
                .record(testRecord)
                .changes("{}")
                .reason("Existing reason")
                .status(ChangeRequest.Status.IN_PROGRESS)
                .requestedBy(testUser)
                .build();
        existingRequest = changeRequestRepository.save(existingRequest);

        WorkflowInstance instance = WorkflowInstance.builder()
                .id(UUID.randomUUID())
                .workflow(testWorkflow)
                .changeRequest(existingRequest)
                .record(testRecord)
                .status(WorkflowInstance.Status.IN_PROGRESS)
                .currentStep(1)
                .build();
        workflowInstanceRepository.save(instance);

        SubmitChangeRequestRequest request = new SubmitChangeRequestRequest();
        request.setChanges(Map.of("name", "Updated"));
        request.setReason("New reason");

        // When & Then
        assertThatThrownBy(() -> changeRequestService.submitForApproval(testRecord.getId(), request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("already has an active approval process");
    }

    @Test
    @DisplayName("Должен получить запрос на изменение по ID")
    void shouldGetChangeRequestById() {
        // Given
        ChangeRequest changeRequest = ChangeRequest.builder()
                .id(UUID.randomUUID())
                .record(testRecord)
                .changes("{\"name\":\"Updated\"}")
                .reason("Test reason")
                .status(ChangeRequest.Status.PENDING)
                .requestedBy(testUser)
                .build();
        changeRequest = changeRequestRepository.save(changeRequest);

        // When
        ChangeRequestResponse response = changeRequestService.getChangeRequestById(changeRequest.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(changeRequest.getId());
        assertThat(response.getReason()).isEqualTo("Test reason");
    }
}
