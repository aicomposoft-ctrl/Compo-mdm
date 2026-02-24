package com.compo.mdm.controller;

import com.compo.mdm.dto.*;
import com.compo.mdm.entity.DataQualityMetric;
import com.compo.mdm.entity.DataQualityScore;
import com.compo.mdm.entity.DataSteward;
import com.compo.mdm.entity.QualityImprovementPlan;
import com.compo.mdm.entity.QualityImprovementTask;
import com.compo.mdm.service.DataQualityService;
import com.compo.mdm.service.DataStewardService;
import com.compo.mdm.service.QualityImprovementPlanService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/data-quality")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Data Quality", description = "API для управления качеством данных")
public class DataQualityController {

    private final DataQualityService dataQualityService;
    private final DataStewardService dataStewardService;
    private final QualityImprovementPlanService planService;
    private final ObjectMapper objectMapper;

    @PostMapping("/metrics")
    @Operation(summary = "Создать метрику качества данных")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    public ResponseEntity<DataQualityMetricResponse> createMetric(
            @Valid @RequestBody CreateMetricRequest request) {
        log.debug("POST /api/v1/data-quality/metrics - Creating metric");
        DataQualityMetric metric = dataQualityService.createMetric(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMetricResponse(metric));
    }

    @GetMapping("/metrics/models/{modelId}")
    @Operation(summary = "Получить список метрик для модели")
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
    public ResponseEntity<List<DataQualityMetricResponse>> getMetrics(@PathVariable UUID modelId) {
        log.debug("GET /api/v1/data-quality/metrics/models/{} - Getting metrics", modelId);
        List<DataQualityMetric> metrics = dataQualityService.getMetricsByModelId(modelId);
        List<DataQualityMetricResponse> responses = metrics.stream()
                .map(this::toMetricResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/scores/calculate")
    @Operation(summary = "Рассчитать оценки качества")
    @PreAuthorize("hasPermission('MODEL', 'READ')")
    public ResponseEntity<CalculationResultResponse> calculateScores(
            @Valid @RequestBody CalculateScoresRequest request) {
        log.debug("POST /api/v1/data-quality/scores/calculate - Calculating scores");
        
        if (request.getRecordId() != null) {
            // Расчет для одной записи
            dataQualityService.calculateQualityScore(request.getRecordId(), request.getModelId());
            return ResponseEntity.ok(CalculationResultResponse.builder()
                    .totalRecords(1L)
                    .calculatedCount(1)
                    .message("Quality score calculated successfully")
                    .build());
        } else {
            // Массовый расчет для модели
            CalculationResultResponse result = dataQualityService.calculateQualityScoresForModel(
                    request.getModelId(), 100);
            return ResponseEntity.ok(result);
        }
    }

    @GetMapping("/scores/records/{recordId}")
    @Operation(summary = "Получить оценку качества для записи")
    @PreAuthorize("hasPermission(#recordId, 'RECORD', 'READ')")
    public ResponseEntity<DataQualityScoreResponse> getScore(@PathVariable UUID recordId) {
        log.debug("GET /api/v1/data-quality/scores/records/{} - Getting score", recordId);
        DataQualityScore score = dataQualityService.getScoreByRecordId(recordId)
                .orElseThrow(() -> new com.compo.mdm.exception.ResourceNotFoundException(
                        "Quality score not found for record: " + recordId));
        return ResponseEntity.ok(toScoreResponse(score));
    }

    @GetMapping("/reports/models/{modelId}")
    @Operation(summary = "Получить отчет о качестве данных модели")
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
    public ResponseEntity<QualityReportResponse> getReport(
            @PathVariable UUID modelId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        log.debug("GET /api/v1/data-quality/reports/models/{} - Getting report", modelId);
        QualityReportResponse report = dataQualityService.getQualityReport(modelId, dateFrom, dateTo);
        return ResponseEntity.ok(report);
    }

    @PostMapping("/stewards")
    @Operation(summary = "Назначить Data Steward")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    public ResponseEntity<DataStewardResponse> assignSteward(
            @Valid @RequestBody AssignStewardRequest request) {
        log.debug("POST /api/v1/data-quality/stewards - Assigning steward");
        DataSteward steward = dataStewardService.assignSteward(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toStewardResponse(steward));
    }

    @PostMapping("/improvement-plans")
    @Operation(summary = "Создать план улучшения качества")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    public ResponseEntity<QualityImprovementPlanResponse> createPlan(
            @Valid @RequestBody CreateImprovementPlanRequest request) {
        log.debug("POST /api/v1/data-quality/improvement-plans - Creating plan");
        QualityImprovementPlan plan = planService.createPlan(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toPlanResponse(plan));
    }

    // Helper methods для преобразования Entity в Response
    private DataQualityMetricResponse toMetricResponse(DataQualityMetric metric) {
        Map<String, Object> config = null;
        try {
            config = objectMapper.readValue(metric.getConfig(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse metric config", e);
        }
        
        return DataQualityMetricResponse.builder()
                .id(metric.getId())
                .modelId(metric.getModel().getId())
                .name(metric.getName())
                .type(metric.getType())
                .weight(metric.getWeight())
                .config(config)
                .isActive(metric.getIsActive())
                .createdAt(metric.getCreatedAt())
                .updatedAt(metric.getUpdatedAt())
                .build();
    }

    private DataQualityScoreResponse toScoreResponse(DataQualityScore score) {
        Map<UUID, BigDecimal> metricScores = null;
        try {
            metricScores = objectMapper.readValue(score.getMetricScores(), 
                    new TypeReference<Map<UUID, BigDecimal>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse metric scores", e);
            metricScores = new java.util.HashMap<>();
        }
        
        return DataQualityScoreResponse.builder()
                .recordId(score.getRecord().getId())
                .modelId(score.getModel().getId())
                .overallScore(score.getOverallScore())
                .metricScores(metricScores)
                .calculatedAt(score.getCalculatedAt())
                .build();
    }

    private DataStewardResponse toStewardResponse(DataSteward steward) {
        return DataStewardResponse.builder()
                .id(steward.getId())
                .userId(steward.getUser().getId())
                .username(steward.getUser().getUsername())
                .modelId(steward.getModel().getId())
                .modelName(steward.getModel().getName())
                .businessUnitId(steward.getBusinessUnitId())
                .assignedAt(steward.getAssignedAt())
                .assignedById(steward.getAssignedBy() != null ? steward.getAssignedBy().getId() : null)
                .assignedByUsername(steward.getAssignedBy() != null ? steward.getAssignedBy().getUsername() : null)
                .build();
    }

    private QualityImprovementPlanResponse toPlanResponse(QualityImprovementPlan plan) {
        List<QualityImprovementTaskResponse> taskResponses = plan.getTasks().stream()
                .map(this::toTaskResponse)
                .collect(Collectors.toList());
        
        return QualityImprovementPlanResponse.builder()
                .id(plan.getId())
                .modelId(plan.getModel().getId())
                .modelName(plan.getModel().getName())
                .name(plan.getName())
                .description(plan.getDescription())
                .status(plan.getStatus())
                .createdById(plan.getCreatedBy() != null ? plan.getCreatedBy().getId() : null)
                .createdByUsername(plan.getCreatedBy() != null ? plan.getCreatedBy().getUsername() : null)
                .createdAt(plan.getCreatedAt())
                .updatedAt(plan.getUpdatedAt())
                .tasks(taskResponses)
                .build();
    }

    private QualityImprovementTaskResponse toTaskResponse(QualityImprovementTask task) {
        return QualityImprovementTaskResponse.builder()
                .id(task.getId())
                .planId(task.getPlan().getId())
                .description(task.getDescription())
                .status(task.getStatus())
                .assignedToId(task.getAssignedTo() != null ? task.getAssignedTo().getId() : null)
                .assignedToUsername(task.getAssignedTo() != null ? task.getAssignedTo().getUsername() : null)
                .dueDate(task.getDueDate())
                .completedAt(task.getCompletedAt())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}
