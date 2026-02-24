package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataSourceMonitoringResponse {
    private UUID dataSourceId;
    private String dataSourceName;
    private String status;
    private LocalDateTime lastSyncAt;
    private String syncSchedule;
    
    // Статистика по raw data records
    private long totalRawRecords;
    private long pendingRecords;
    private long processingRecords;
    private long processedRecords;
    private long errorRecords;
    private long skippedRecords;
    
    // Статистика по mapping executions
    private long totalMappings;
    private long pendingMappings;
    private long successMappings;
    private long errorMappings;
    
    // Последняя ошибка
    private String lastErrorMessage;
    private LocalDateTime lastErrorAt;
    
    // Время последней успешной обработки
    private LocalDateTime lastSuccessfulProcessAt;
}
