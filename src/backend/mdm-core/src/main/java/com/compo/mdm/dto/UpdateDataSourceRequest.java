package com.compo.mdm.dto;

import com.compo.mdm.entity.DataSource;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class UpdateDataSourceRequest {
    
    private String name;
    
    private String description;
    
    private DataSource.SourceType sourceType;
    
    private Map<String, Object> connectionConfig;
    
    private Map<String, Object> metadata;
    
    private DataSource.Status status;
    
    private String syncSchedule; // Cron expression
    
    private UUID tenantId;
}
