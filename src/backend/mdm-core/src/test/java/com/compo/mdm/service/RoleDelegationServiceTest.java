package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRoleDelegationRequest;
import com.compo.mdm.entity.Role;
import com.compo.mdm.entity.RoleDelegation;
import com.compo.mdm.entity.User;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.entity.UserRoleAssignment;
import com.compo.mdm.repository.RoleDelegationRepository;
import com.compo.mdm.repository.RoleRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("RoleDelegationService Unit Tests")
class RoleDelegationServiceTest {

    @Autowired
    private RoleDelegationService roleDelegationService;

    @Autowired
    private RoleDelegationRepository roleDelegationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User delegator;
    private User delegatee;
    private Role testRole;

    @BeforeEach
    void setUp() {
        roleDelegationRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        // Создаем пользователей
        delegator = User.builder()
                .username("delegator")
                .email("delegator@test.com")
                .password(passwordEncoder.encode("password"))
                .role(com.compo.mdm.entity.UserRole.ADMIN)
                .enabled(true)
                .build();
        delegator = userRepository.save(delegator);

        delegatee = User.builder()
                .username("delegatee")
                .email("delegatee@test.com")
                .password(passwordEncoder.encode("password"))
                .role(com.compo.mdm.entity.UserRole.USER)
                .enabled(true)
                .build();
        delegatee = userRepository.save(delegatee);

        // Создаем роль
        testRole = Role.builder()
                .name("Test Role")
                .description("Test role")
                .build();
        testRole = roleRepository.save(testRole);

        // Назначаем роль делегирующему пользователю напрямую
        UserRoleAssignment userRole = UserRoleAssignment.builder()
                .user(delegator)
                .role(testRole)
                .assignedAt(LocalDateTime.now())
                .assignedBy(delegator)
                .build();
        userRoleRepository.save(userRole);
    }

    @Test
    @DisplayName("Должен создать делегирование роли")
    void shouldCreateRoleDelegation() {
        // Given
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime endDate = LocalDateTime.now().plusDays(8);
        CreateRoleDelegationRequest request = CreateRoleDelegationRequest.builder()
                .delegateeId(delegatee.getId())
                .roleId(testRole.getId())
                .startDate(startDate)
                .endDate(endDate)
                .build();

        // When
        var response = roleDelegationService.delegateRole(request, delegator.getId());

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getDelegator().getId()).isEqualTo(delegator.getId());
        assertThat(response.getDelegatee().getId()).isEqualTo(delegatee.getId());
        assertThat(response.getRole().getId()).isEqualTo(testRole.getId());
        assertThat(response.getStartDate()).isEqualTo(startDate);
        assertThat(response.getEndDate()).isEqualTo(endDate);
        assertThat(response.getRevokedAt()).isNull();
    }

    @Test
    @DisplayName("Должен выбросить исключение при неверных датах")
    void shouldThrowExceptionForInvalidDates() {
        // Given
        LocalDateTime startDate = LocalDateTime.now().plusDays(8);
        LocalDateTime endDate = LocalDateTime.now().plusDays(1); // endDate < startDate
        CreateRoleDelegationRequest request = CreateRoleDelegationRequest.builder()
                .delegateeId(delegatee.getId())
                .roleId(testRole.getId())
                .startDate(startDate)
                .endDate(endDate)
                .build();

        // When & Then
        assertThatThrownBy(() -> roleDelegationService.delegateRole(request, delegator.getId()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("Должен выбросить исключение при дате начала в прошлом")
    void shouldThrowExceptionForStartDateInPast() {
        // Given
        LocalDateTime startDate = LocalDateTime.now().minusDays(1);
        LocalDateTime endDate = LocalDateTime.now().plusDays(7);
        CreateRoleDelegationRequest request = CreateRoleDelegationRequest.builder()
                .delegateeId(delegatee.getId())
                .roleId(testRole.getId())
                .startDate(startDate)
                .endDate(endDate)
                .build();

        // When & Then
        assertThatThrownBy(() -> roleDelegationService.delegateRole(request, delegator.getId()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("Должен отозвать делегирование")
    void shouldRevokeDelegation() {
        // Given
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime endDate = LocalDateTime.now().plusDays(8);
        CreateRoleDelegationRequest request = CreateRoleDelegationRequest.builder()
                .delegateeId(delegatee.getId())
                .roleId(testRole.getId())
                .startDate(startDate)
                .endDate(endDate)
                .build();
        RoleDelegation delegation = roleDelegationService.delegateRole(request, delegator.getId());

        // When
        roleDelegationService.revokeDelegation(delegation.getId(), delegator.getId());

        // Then
        RoleDelegation revoked = roleDelegationRepository.findById(delegation.getId()).orElseThrow();
        assertThat(revoked.getRevokedAt()).isNotNull();
    }

    @Test
    @DisplayName("Должен получить активные делегирования для пользователя")
    void shouldGetActiveDelegationsForUser() {
        // Given
        // Используем startDate в прошлом для активного делегирования
        LocalDateTime startDate = LocalDateTime.now().minusDays(1);
        LocalDateTime endDate = LocalDateTime.now().plusDays(7);
        // Создаем делегирование напрямую, минуя валидацию дат
        RoleDelegation delegation = RoleDelegation.builder()
                .delegator(delegator)
                .delegatee(delegatee)
                .role(testRole)
                .startDate(startDate)
                .endDate(endDate)
                .build();
        roleDelegationRepository.save(delegation);

        // When
        List<RoleDelegation> delegations = roleDelegationService.getActiveDelegationsForUser(delegatee.getId());

        // Then
        assertThat(delegations).hasSize(1);
        assertThat(delegations.get(0).isActive()).isTrue();
    }
}
