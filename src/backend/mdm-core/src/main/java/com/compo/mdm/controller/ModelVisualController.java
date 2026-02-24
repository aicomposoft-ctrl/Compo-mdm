package com.compo.mdm.controller;

import com.compo.mdm.dto.SaveLayoutRequest;
import com.compo.mdm.dto.ValidateModelRequest;
import com.compo.mdm.dto.ValidationResult;
import com.compo.mdm.dto.VisualModelStructureResponse;
import com.compo.mdm.service.ModelVisualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Вспомогательный контроллер не используется в основном потоке (вся функциональность
 * визуального редактора вынесена в {@link ModelController}).
 *
 * Оставлен как задел на будущее и для обратной совместимости тестов, но без
 * публичного @RequestMapping, чтобы не создавать конфликтов маршрутов.
 */
@RestController
@RequestMapping("/api/v1/_unused-visual-models")
@RequiredArgsConstructor
@Slf4j
public class ModelVisualController {

    private final ModelVisualService modelVisualService;

    @GetMapping("/{id}/visual-structure")
    public ResponseEntity<VisualModelStructureResponse> getVisualStructure(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean includeRelationships) {
        log.debug("Getting visual structure for model (unused endpoint): {}", id);
        VisualModelStructureResponse response = modelVisualService.getVisualStructure(id, includeRelationships);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/layout")
    public ResponseEntity<Void> saveLayout(
            @PathVariable UUID id,
            @RequestBody SaveLayoutRequest request) {
        log.debug("Saving layout for model (unused endpoint): {}", id);
        modelVisualService.saveLayout(id, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/validate")
    public ResponseEntity<ValidationResult> validateModel(
            @RequestBody ValidateModelRequest request) {
        log.debug("Validating model structure (unused endpoint)");
        ValidationResult result = modelVisualService.validateModelStructure(request);
        return ResponseEntity.ok(result);
    }
}
