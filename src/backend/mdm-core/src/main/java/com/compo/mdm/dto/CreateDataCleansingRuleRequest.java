package com.compo.mdm.dto;

import com.compo.mdm.entity.DataCleansingRule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class CreateDataCleansingRuleRequest {
    
    @NotBlank(message = "Название правила обязательно")
    private String name;
    
    private String description;
    
    @NotNull(message = "Тип правила обязателен")
    private DataCleansingRule.RuleType ruleType;
    
    private DataCleansingRule.AppliesTo appliesTo = DataCleansingRule.AppliesTo.ALL;
    
    @NotNull(message = "Конфигурация правила обязательна")
    private Map<String, Object> ruleConfig;
    
    private Boolean isActive = true;
    
    private Integer priority = 0;
    
    private UUID modelId;
    
    private UUID dataSourceId;
    
    private UUID tenantId;
}
