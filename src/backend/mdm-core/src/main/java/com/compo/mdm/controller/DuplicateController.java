package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateDuplicateMatchingRuleRequest;
import com.compo.mdm.dto.DuplicateGroupResponse;
import com.compo.mdm.dto.DuplicateMatchingRuleResponse;
import com.compo.mdm.dto.MergeDuplicatesRequest;
import com.compo.mdm.dto.RecordResponse;
import com.compo.mdm.entity.DuplicateGroup;
import com.compo.mdm.entity.DuplicateMatchingRule;
import com.compo.mdm.repository.DuplicateMatchingRuleRepository;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.security.SecurityUtils;
import com.compo.mdm.service.DuplicateDetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/models/{modelId}/duplicates")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Duplicates", description = "API для работы с дубликатами записей")
public class DuplicateController {

    private final DuplicateDetectionService duplicateDetectionService;
    private final DuplicateMatchingRuleRepository matchingRuleRepository;
    private final ModelRepository modelRepository;

    @PostMapping("/detect")
    @Operation(summary = "Запустить обнаружение дубликатов для модели")
    public ResponseEntity<DetectDuplicatesResponse> detectDuplicates(@PathVariable UUID modelId) {
        log.debug("POST /api/v1/models/{}/duplicates/detect", modelId);

        int groupsCreated = duplicateDetectionService.detectDuplicates(modelId);
        return ResponseEntity.ok(new DetectDuplicatesResponse(groupsCreated));
    }

    @GetMapping("/groups")
    @Operation(summary = "Получить список групп дубликатов")
    public ResponseEntity<Page<DuplicateGroupResponse>> getDuplicateGroups(
            @PathVariable UUID modelId,
            @RequestParam(required = false) DuplicateGroup.Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.debug("GET /api/v1/models/{}/duplicates/groups", modelId);

        Pageable pageable = PageRequest.of(page, size);
        Page<DuplicateGroupResponse> groups = duplicateDetectionService.getDuplicateGroups(modelId, status, pageable);
        return ResponseEntity.ok(groups);
    }

    @GetMapping("/groups/{groupId}")
    @Operation(summary = "Получить группу дубликатов по ID")
    public ResponseEntity<DuplicateGroupResponse> getDuplicateGroup(
            @PathVariable UUID modelId,
            @PathVariable UUID groupId
    ) {
        log.debug("GET /api/v1/models/{}/duplicates/groups/{}", modelId, groupId);

        DuplicateGroupResponse group = duplicateDetectionService.getDuplicateGroupById(groupId);
        return ResponseEntity.ok(group);
    }

    @GetMapping("/rules")
    @Operation(summary = "Получить правила сопоставления для модели")
    public ResponseEntity<List<DuplicateMatchingRuleResponse>> getMatchingRules(@PathVariable UUID modelId) {
        log.debug("GET /api/v1/models/{}/duplicates/rules", modelId);

        List<DuplicateMatchingRule> rules = matchingRuleRepository.findByModelId(modelId);
        List<DuplicateMatchingRuleResponse> responses = rules.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/rules")
    @Operation(summary = "Создать правило сопоставления")
    public ResponseEntity<DuplicateMatchingRuleResponse> createMatchingRule(
            @PathVariable UUID modelId,
            @Valid @RequestBody CreateDuplicateMatchingRuleRequest request
    ) {
        log.debug("POST /api/v1/models/{}/duplicates/rules", modelId);

        var model = modelRepository.findById(modelId)
                .orElseThrow(() -> new RuntimeException("Model not found: " + modelId));

        DuplicateMatchingRule rule = DuplicateMatchingRule.builder()
                .model(model)
                .attributeName(request.getAttributeName())
                .weight(request.getWeight())
                .algorithm(request.getAlgorithm())
                .threshold(request.getThreshold())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        rule = matchingRuleRepository.save(rule);
        return ResponseEntity.ok(toResponse(rule));
    }

    @PutMapping("/groups/{groupId}/golden")
    @Operation(summary = "Установить золотую запись в группе")
    public ResponseEntity<Void> setGoldenRecord(
            @PathVariable UUID modelId,
            @PathVariable UUID groupId,
            @RequestParam UUID recordId
    ) {
        log.debug("PUT /api/v1/models/{}/duplicates/groups/{}/golden?recordId={}", modelId, groupId, recordId);

        duplicateDetectionService.setGoldenRecord(groupId, recordId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/groups/{groupId}/merge")
    @Operation(summary = "Объединить дубликаты в золотую запись")
    public ResponseEntity<RecordResponse> mergeDuplicates(
            @PathVariable UUID modelId,
            @PathVariable UUID groupId,
            @Valid @RequestBody MergeDuplicatesRequest request
    ) {
        log.debug("POST /api/v1/models/{}/duplicates/groups/{}/merge", modelId, groupId);

        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        RecordResponse response = duplicateDetectionService.mergeDuplicates(groupId, request, userId);
        return ResponseEntity.ok(response);
    }

    private DuplicateMatchingRuleResponse toResponse(DuplicateMatchingRule rule) {
        return DuplicateMatchingRuleResponse.builder()
                .id(rule.getId())
                .modelId(rule.getModel().getId())
                .attributeName(rule.getAttributeName())
                .weight(rule.getWeight())
                .algorithm(rule.getAlgorithm())
                .threshold(rule.getThreshold())
                .isActive(rule.getIsActive())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }

    private static class DetectDuplicatesResponse {
        private final int groupsCreated;

        public DetectDuplicatesResponse(int groupsCreated) {
            this.groupsCreated = groupsCreated;
        }

        public int getGroupsCreated() {
            return groupsCreated;
        }
    }
}
