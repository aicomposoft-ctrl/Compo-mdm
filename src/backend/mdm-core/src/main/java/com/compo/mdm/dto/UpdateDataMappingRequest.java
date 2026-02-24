package com.compo.mdm.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
public class UpdateDataMappingRequest {
    
    private UUID dataSourceId;
    
    private UUID modelId;
    
    private String name;
    
    private String description;
    
    private Boolean isActive;
    
    private List<Map<String, Object>> mappingRules;
    
    private Map<String, Object> transformationRules;
    
    private Map<String, Object> validationRules;
    
    private UUID tenantId;
}
