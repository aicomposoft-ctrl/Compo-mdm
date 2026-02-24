package com.compo.mdm.service;

import com.compo.mdm.dto.AssignStewardRequest;
import com.compo.mdm.entity.DataSteward;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.User;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.DataStewardRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RecordRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.AuditLogService;
import com.compo.mdm.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DataStewardService {

    private final DataStewardRepository stewardRepository;
    private final UserRepository userRepository;
    private final ModelRepository modelRepository;
    private final RecordRepository recordRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public DataSteward assignSteward(AssignStewardRequest request) {
        log.debug("Assigning Data Steward: user {} to model {}", request.getUserId(), request.getModelId());
        
        // Валидация
        if (request.getUserId() == null) {
            throw new ValidationException("User ID is required");
        }
        
        if (request.getModelId() == null) {
            throw new ValidationException("Model ID is required");
        }
        
        // Проверка существования пользователя
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getUserId()));
        
        // Проверка существования модели
        Model model = modelRepository.findById(request.getModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + request.getModelId()));
        
        // Проверка, не назначен ли уже этот пользователь
        if (stewardRepository.findByUserIdAndModelId(request.getUserId(), request.getModelId()).isPresent()) {
            throw new ValidationException("User is already assigned as Data Steward for this model");
        }
        
        // Получение текущего пользователя
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        User assignedBy = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found: " + currentUserId));
        
        // Создание назначения
        DataSteward steward = DataSteward.builder()
                .id(UUID.randomUUID())
                .user(user)
                .model(model)
                .businessUnitId(request.getBusinessUnitId())
                .assignedBy(assignedBy)
                .build();
        
        steward = stewardRepository.save(steward);
        
        log.info("Data Steward assigned: user {} to model {}", request.getUserId(), request.getModelId());
        
        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("userId", request.getUserId());
        changes.put("modelId", request.getModelId());
        changes.put("assignedBy", currentUserId);
        
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.DATA_STEWARD,
                steward.getId(),
                "Data Steward assigned: " + user.getUsername(),
                request.getModelId(),
                changes
        );
        
        return steward;
    }

    public void notifyAboutLowQuality(UUID modelId, UUID recordId, java.math.BigDecimal overallScore) {
        log.debug("Notifying Data Stewards about low quality: model {}, record {}, score {}", 
                modelId, recordId, overallScore);
        
        // Получение всех Data Stewards для модели
        List<DataSteward> stewards = stewardRepository.findByModelId(modelId);
        
        if (stewards == null || stewards.isEmpty()) {
            log.debug("No Data Stewards assigned for model: {}", modelId);
            return;
        }
        
        // Получение записи для имени
        String recordName = "Record " + recordId.toString().substring(0, 8);
        try {
            com.compo.mdm.entity.Record record = recordRepository.findById(recordId).orElse(null);
            
            if (record != null) {
                try {
                    Map<String, Object> recordData = objectMapper.readValue(
                            record.getData(), 
                            new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}
                    );
                    if (recordData.containsKey("name")) {
                        recordName = recordData.get("name").toString();
                    }
                } catch (Exception e) {
                    // Игнорируем ошибки парсинга
                }
            }
        } catch (Exception e) {
            log.warn("Failed to get record for notification", e);
        }
        
        // Создание уведомления для каждого Data Steward
        for (DataSteward steward : stewards) {
            try {
                notificationService.createNotification(
                        steward.getUser().getId(),
                        com.compo.mdm.entity.Notification.Type.DATA_CHANGED,
                        "Low data quality detected: " + recordName,
                        String.format("Record has quality score of %.2f%%. Please review and improve.", 
                                overallScore.doubleValue()),
                        Map.of(
                                "modelId", modelId.toString(),
                                "recordId", recordId.toString(),
                                "overallScore", overallScore.toString()
                        )
                );
            } catch (Exception e) {
                log.warn("Failed to send notification to Data Steward: {}", steward.getUser().getId(), e);
            }
        }
    }
}
