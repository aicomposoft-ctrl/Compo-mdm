package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationMonitoringSummaryResponse {
    private int totalDataSources;
    private int activeDataSources;
    private int inactiveDataSources;
    private int errorDataSources;
    private int pausedDataSources;
    
    private long totalRawRecords;
    private long pendingRawRecords;
    private long processedRawRecords;
    private long errorRawRecords;
    
    private long totalMappings;
    private long successMappings;
    private long errorMappings;
    
    private List<DataSourceMonitoringResponse> dataSources;
}
