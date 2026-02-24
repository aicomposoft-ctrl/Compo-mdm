package com.compo.mdm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
public class CreateDataMappingRequest {
    
    @NotNull(message = "ID источника данных обязателен")
    private UUID dataSourceId;
    
    @NotNull(message = "ID модели обязателен")
    private UUID modelId;
    
    @NotBlank(message = "Название маппинга обязательно")
    private String name;
    
    private String description;
    
    private Boolean isActive = true;
    
    @NotNull(message = "Правила маппинга обязательны")
    private List<Map<String, Object>> mappingRules; // [{"sourceField": "name", "targetAttribute": "name", "transformation": {...}}]
    
    private Map<String, Object> transformationRules;
    
    private Map<String, Object> validationRules;
    
    private UUID tenantId;
}
