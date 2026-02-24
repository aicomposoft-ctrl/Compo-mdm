package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateModelRequest;
import com.compo.mdm.dto.ModelResponse;
import com.compo.mdm.dto.UpdateModelRequest;
import com.compo.mdm.dto.SaveLayoutRequest;
import com.compo.mdm.dto.ValidateModelRequest;
import com.compo.mdm.dto.ValidationResult;
import com.compo.mdm.dto.VisualModelStructureResponse;
import com.compo.mdm.service.ModelService;
import com.compo.mdm.service.ModelVisualService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/models")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Models", description = "API для управления моделями данных")
public class ModelController {

    private final ModelService modelService;
    private final ModelVisualService modelVisualService;

    @Operation(
            summary = "Создать модель данных",
            description = "Создает новую модель данных с указанными атрибутами"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Модель успешно создана"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации данных"),
            @ApiResponse(responseCode = "409", description = "Модель с таким именем уже существует")
    })
    @PostMapping
    @PreAuthorize("hasPermission('MODEL', 'CREATE')")
    public ResponseEntity<ModelResponse> createModel(
            @Parameter(description = "Данные модели для создания")
            @Valid @RequestBody CreateModelRequest request) {
        log.debug("POST /api/v1/models - Creating model: {}", request.getName());
        
        // Получаем userId из SecurityContext (JWT токена)
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        
        ModelResponse response = modelService.createModel(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Получить модель по ID",
            description = "Возвращает детальную информацию о модели данных"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Модель найдена"),
            @ApiResponse(responseCode = "404", description = "Модель не найдена")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'MODEL', 'READ')")
    public ResponseEntity<ModelResponse> getModelById(
            @Parameter(description = "ID модели")
            @PathVariable UUID id) {
        log.debug("GET /api/v1/models/{}", id);
        ModelResponse response = modelService.getModelById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить визуальную структуру модели для low-code редактора.
     */
    @Operation(
            summary = "Получить визуальную структуру модели",
            description = "Возвращает данные для визуального редактора (узлы, связи, layout)"
    )
    @GetMapping("/{id}/visual-structure")
    @PreAuthorize("hasPermission(#id, 'MODEL', 'READ')")
    public ResponseEntity<VisualModelStructureResponse> getVisualStructure(
            @Parameter(description = "ID модели")
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean includeRelationships) {
        log.debug("GET /api/v1/models/{}/visual-structure", id);
        VisualModelStructureResponse response =
                modelVisualService.getVisualStructure(id, includeRelationships);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Получить все модели",
            description = "Возвращает список всех моделей данных"
    )
    @GetMapping
    @PreAuthorize("hasPermission('MODEL', 'READ')")
    public ResponseEntity<List<ModelResponse>> getAllModels() {
        log.debug("GET /api/v1/models");
        List<ModelResponse> response = modelService.getAllModels();
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Обновить модель данных",
            description = "Обновляет существующую модель данных, включая атрибуты"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Модель успешно обновлена"),
            @ApiResponse(responseCode = "404", description = "Модель не найдена"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации данных")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'MODEL', 'UPDATE')")
    public ResponseEntity<ModelResponse> updateModel(
            @Parameter(description = "ID модели")
            @PathVariable UUID id,
            @Parameter(description = "Данные для обновления модели")
            @Valid @RequestBody UpdateModelRequest request) {
        log.debug("PUT /api/v1/models/{} - Updating model", id);
        
        // Получаем userId из SecurityContext (JWT токена)
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        
        ModelResponse response = modelService.updateModel(id, request, userId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'MODEL', 'UPDATE')")
    public ResponseEntity<ModelResponse> patchModel(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateModelRequest request) {
        log.debug("PATCH /api/v1/models/{} - Partially updating model", id);
        
        // Получаем userId из SecurityContext (JWT токена)
        UUID userId = com.compo.mdm.security.SecurityUtils.getCurrentUserIdOrThrow();
        
        // Для PATCH используем тот же метод updateModel
        ModelResponse response = modelService.updateModel(id, request, userId);
        return ResponseEntity.ok(response);
    }
}
