package com.compo.mdm.dto;

import com.compo.mdm.entity.DataSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class CreateDataSourceRequest {
    
    @NotBlank(message = "Название источника данных обязательно")
    private String name;
    
    private String description;
    
    @NotNull(message = "Тип источника данных обязателен")
    private DataSource.SourceType sourceType;
    
    private Map<String, Object> connectionConfig;
    
    private Map<String, Object> metadata;
    
    private String syncSchedule; // Cron expression
    
    private UUID tenantId;
}
