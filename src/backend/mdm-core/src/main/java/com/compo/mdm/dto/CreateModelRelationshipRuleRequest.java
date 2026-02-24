package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class CreateModelRelationshipRuleRequest {
    
    @NotNull(message = "Source model ID is required")
    private UUID sourceModelId;
    
    @NotNull(message = "Target model ID is required")
    private UUID targetModelId;
    
    @NotNull(message = "Relationship type ID is required")
    private UUID relationshipTypeId;
    
    @NotNull(message = "Allowed flag is required")
    private Boolean allowed;
    
    private Integer maxConnections; // NULL = без ограничений
    
    private Map<String, Object> validationRules;
}
