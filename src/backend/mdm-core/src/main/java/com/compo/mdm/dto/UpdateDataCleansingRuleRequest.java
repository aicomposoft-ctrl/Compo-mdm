package com.compo.mdm.dto;

import com.compo.mdm.entity.DataCleansingRule;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class UpdateDataCleansingRuleRequest {
    
    private String name;
    
    private String description;
    
    private DataCleansingRule.RuleType ruleType;
    
    private DataCleansingRule.AppliesTo appliesTo;
    
    private Map<String, Object> ruleConfig;
    
    private Boolean isActive;
    
    private Integer priority;
    
    private UUID modelId;
    
    private UUID dataSourceId;
    
    private UUID tenantId;
}
