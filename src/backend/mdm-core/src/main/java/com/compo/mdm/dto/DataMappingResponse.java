package com.compo.mdm.dto;

import com.compo.mdm.entity.DataMapping;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataMappingResponse {
    
    private UUID id;
    private UUID dataSourceId;
    private String dataSourceName;
    private UUID modelId;
    private String modelName;
    private String name;
    private String description;
    private Boolean isActive;
    private JsonNode mappingRules;
    private JsonNode transformationRules;
    private JsonNode validationRules;
    private UUID tenantId;
    private UUID createdBy;
    private LocalDateTime createdAt;
    private UUID updatedBy;
    private LocalDateTime updatedAt;
    
    public static DataMappingResponse fromEntity(DataMapping mapping, ObjectMapper objectMapper) {
        try {
            JsonNode mappingRulesNode = objectMapper.valueToTree(mapping.getMappingRules());
            
            JsonNode transformationRulesNode = null;
            if (mapping.getTransformationRules() != null) {
                transformationRulesNode = objectMapper.valueToTree(mapping.getTransformationRules());
            }
            
            JsonNode validationRulesNode = null;
            if (mapping.getValidationRules() != null) {
                validationRulesNode = objectMapper.valueToTree(mapping.getValidationRules());
            }
            
            return DataMappingResponse.builder()
                    .id(mapping.getId())
                    .dataSourceId(mapping.getDataSource().getId())
                    .dataSourceName(mapping.getDataSource().getName())
                    .modelId(mapping.getModel().getId())
                    .modelName(mapping.getModel().getName())
                    .name(mapping.getName())
                    .description(mapping.getDescription())
                    .isActive(mapping.getIsActive())
                    .mappingRules(mappingRulesNode)
                    .transformationRules(transformationRulesNode)
                    .validationRules(validationRulesNode)
                    .tenantId(mapping.getTenantId())
                    .createdBy(mapping.getCreatedBy())
                    .createdAt(mapping.getCreatedAt())
                    .updatedBy(mapping.getUpdatedBy())
                    .updatedAt(mapping.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error converting DataMapping to response", e);
        }
    }
}
