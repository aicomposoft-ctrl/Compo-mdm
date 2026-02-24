package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {
    // Статистика по моделям
    private long totalModels;
    private long modelsWithRecords;
    
    // Статистика по записям
    private long totalRecords;
    private long draftRecords;
    private long activeRecords;
    private long archivedRecords;
    private Map<String, Long> recordsByModel; // modelId -> count
    
    // Статистика по источникам данных
    private long totalDataSources;
    private long activeDataSources;
    private long errorDataSources;
    
    // Статистика по обработке данных
    private long totalRawRecords;
    private long pendingRawRecords;
    private long processedRawRecords;
    private long errorRawRecords;
    
    // Статистика по маппингам
    private long totalMappings;
    private long activeMappings;
    private long successMappings;
    private long errorMappings;
    
    // Статистика по таксономиям
    private long totalTaxonomies;
    private long totalCategories;
    
    // Статистика по дубликатам
    private long totalDuplicateGroups;
    private long pendingDuplicateGroups;
    private long mergedDuplicateGroups;
    
    // Статистика по пользователям
    private long totalUsers;
    private long activeUsers;
    
    // Последние действия
    private List<AuditLogResponse> recentActivities;
    
    // Статистика по версиям записей
    private long totalRecordVersions;
}
