package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class CreateRawDataRecordRequest {
    
    @NotNull(message = "ID источника данных обязателен")
    private UUID dataSourceId;
    
    @NotNull(message = "Исходные данные обязательны")
    private Map<String, Object> rawData;
    
    private Map<String, Object> metadata;
    
    private UUID tenantId;
}
