package com.compo.mdm.dto;

import com.compo.mdm.entity.DataCleansingRule;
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
public class DataCleansingRuleResponse {
    
    private UUID id;
    private String name;
    private String description;
    private DataCleansingRule.RuleType ruleType;
    private DataCleansingRule.AppliesTo appliesTo;
    private JsonNode ruleConfig;
    private Boolean isActive;
    private Integer priority;
    private UUID modelId;
    private String modelName;
    private UUID dataSourceId;
    private String dataSourceName;
    private UUID tenantId;
    private UUID createdBy;
    private LocalDateTime createdAt;
    private UUID updatedBy;
    private LocalDateTime updatedAt;
    
    public static DataCleansingRuleResponse fromEntity(DataCleansingRule rule, ObjectMapper objectMapper) {
        try {
            JsonNode ruleConfigNode = objectMapper.valueToTree(rule.getRuleConfig());
            
            return DataCleansingRuleResponse.builder()
                    .id(rule.getId())
                    .name(rule.getName())
                    .description(rule.getDescription())
                    .ruleType(rule.getRuleType())
                    .appliesTo(rule.getAppliesTo())
                    .ruleConfig(ruleConfigNode)
                    .isActive(rule.getIsActive())
                    .priority(rule.getPriority())
                    .modelId(rule.getModel() != null ? rule.getModel().getId() : null)
                    .modelName(rule.getModel() != null ? rule.getModel().getName() : null)
                    .dataSourceId(rule.getDataSource() != null ? rule.getDataSource().getId() : null)
                    .dataSourceName(rule.getDataSource() != null ? rule.getDataSource().getName() : null)
                    .tenantId(rule.getTenantId())
                    .createdBy(rule.getCreatedBy())
                    .createdAt(rule.getCreatedAt())
                    .updatedBy(rule.getUpdatedBy())
                    .updatedAt(rule.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error converting DataCleansingRule to response", e);
        }
    }
}
