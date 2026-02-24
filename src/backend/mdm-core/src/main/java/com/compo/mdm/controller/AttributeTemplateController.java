package com.compo.mdm.controller;

import com.compo.mdm.dto.AttributeTemplateResponse;
import com.compo.mdm.dto.CreateAttributeTemplateRequest;
import com.compo.mdm.service.AttributeTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/attribute-templates")
@RequiredArgsConstructor
@Slf4j
public class AttributeTemplateController {

    private final AttributeTemplateService templateService;

    @GetMapping
    public ResponseEntity<List<AttributeTemplateResponse>> getTemplates(
            @RequestParam(required = false) String search) {
        log.debug("Getting attribute templates, search: {}", search);
        List<AttributeTemplateResponse> templates;
        if (search != null && !search.trim().isEmpty()) {
            templates = templateService.searchTemplates(search);
        } else {
            templates = templateService.getTemplatesByUser();
        }
        return ResponseEntity.ok(templates);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AttributeTemplateResponse> getTemplateById(@PathVariable UUID id) {
        log.debug("Getting attribute template by ID: {}", id);
        AttributeTemplateResponse template = templateService.getTemplateById(id);
        return ResponseEntity.ok(template);
    }

    @PostMapping
    public ResponseEntity<AttributeTemplateResponse> createTemplate(
            @RequestBody CreateAttributeTemplateRequest request) {
        log.debug("Creating attribute template: {}", request.getName());
        AttributeTemplateResponse template = templateService.createTemplate(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(template);
    }

    @PostMapping("/{id}/increment-usage")
    public ResponseEntity<Void> incrementUsage(@PathVariable UUID id) {
        log.debug("Incrementing usage count for template: {}", id);
        templateService.incrementUsage(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable UUID id) {
        log.debug("Deleting attribute template: {}", id);
        templateService.deleteTemplate(id);
        return ResponseEntity.ok().build();
    }
}
