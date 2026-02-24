package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRoleDelegationRequest;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.entity.Role;
import com.compo.mdm.entity.RoleDelegation;
import com.compo.mdm.entity.User;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.RoleDelegationRepository;
import com.compo.mdm.repository.RoleRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RoleDelegationService {

    private final RoleDelegationRepository roleDelegationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final AuditLogService auditLogService;

    public RoleDelegation delegateRole(CreateRoleDelegationRequest request, UUID delegatorId) {
        log.debug("Delegating role {} from user {} to user {}", 
                request.getRoleId(), delegatorId, request.getDelegateeId());

        // Валидация
        User delegator = userRepository.findById(delegatorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Пользователь с ID " + delegatorId + " не найден"));

        User delegatee = userRepository.findById(request.getDelegateeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Пользователь с ID " + request.getDelegateeId() + " не найден"));

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Роль с ID " + request.getRoleId() + " не найдена"));

        // Проверить, что делегирующий имеет эту роль
        if (!userRoleRepository.existsByUserIdAndRoleId(delegatorId, request.getRoleId())) {
            throw new ValidationException("Пользователь не имеет роли для делегирования");
        }

        // Проверить даты
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new ValidationException("Дата окончания должна быть позже даты начала");
        }

        if (request.getStartDate().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Дата начала не может быть в прошлом");
        }

        // Проверить на циклическое делегирование
        if (hasCircularDelegation(delegatorId, request.getDelegateeId(), request.getRoleId())) {
            throw new ValidationException("Обнаружено циклическое делегирование");
        }

        // Создать делегирование
        RoleDelegation delegation = RoleDelegation.builder()
                .delegator(delegator)
                .delegatee(delegatee)
                .role(role)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();

        delegation = roleDelegationRepository.save(delegation);

        log.info("Role {} delegated from user {} to user {} until {}", 
                request.getRoleId(), delegatorId, request.getDelegateeId(), request.getEndDate());

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("delegatorId", delegatorId);
        changes.put("delegateeId", request.getDelegateeId());
        changes.put("roleId", request.getRoleId());
        changes.put("startDate", request.getStartDate());
        changes.put("endDate", request.getEndDate());
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.ROLE_DELEGATION,
                delegation.getId(),
                "Role delegation",
                null,
                changes
        );

        return delegation;
    }

    public void revokeDelegation(UUID delegationId, UUID revokedBy) {
        log.debug("Revoking delegation: {}", delegationId);

        RoleDelegation delegation = roleDelegationRepository.findById(delegationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Делегирование с ID " + delegationId + " не найдено"));

        delegation.setRevokedAt(LocalDateTime.now());
        roleDelegationRepository.save(delegation);

        log.info("Delegation {} revoked by user {}", delegationId, revokedBy);

        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("revokedBy", revokedBy);
        changes.put("revokedAt", LocalDateTime.now());
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.ROLE_DELEGATION,
                delegationId,
                "Role delegation revoked",
                null,
                changes
        );
    }

    @Transactional(readOnly = true)
    public List<RoleDelegation> getActiveDelegationsForUser(UUID userId) {
        log.debug("Getting active delegations for user: {}", userId);
        LocalDateTime now = LocalDateTime.now();
        return roleDelegationRepository.findActiveDelegationsForUser(userId, now);
    }

    private boolean hasCircularDelegation(UUID delegatorId, UUID delegateeId, UUID roleId) {
        // Простая проверка: если delegatee уже делегировал эту роль кому-то, кто в цепочке ведет к delegator
        // Для упрощения проверяем только прямые связи
        List<RoleDelegation> delegations = roleDelegationRepository.findByDelegateeId(delegateeId);
        for (RoleDelegation delegation : delegations) {
            if (delegation.getRole().getId().equals(roleId) && 
                delegation.getDelegator().getId().equals(delegatorId)) {
                return true; // Найден цикл
            }
        }
        return false;
    }
}
