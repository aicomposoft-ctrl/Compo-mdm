package com.compo.mdm.service;

import com.compo.mdm.dto.AuditLogResponse;
import com.compo.mdm.dto.DashboardStatsResponse;
import com.compo.mdm.entity.DuplicateGroup;
import com.compo.mdm.entity.Record;
import com.compo.mdm.repository.*;
import com.compo.mdm.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardService {

    private final ModelRepository modelRepository;
    private final RecordRepository recordRepository;
    private final DataSourceRepository dataSourceRepository;
    private final RawDataRecordRepository rawDataRecordRepository;
    private final DataMappingRepository dataMappingRepository;
    private final MappingExecutionRepository mappingExecutionRepository;
    private final TaxonomyRepository taxonomyRepository;
    private final TaxonomyCategoryRepository taxonomyCategoryRepository;
    private final DuplicateGroupRepository duplicateGroupRepository;
    private final UserRepository userRepository;
    private final RecordVersionRepository recordVersionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        log.debug("Getting dashboard stats for tenantId: {}", tenantId);
        
        try {
            // Статистика по моделям
            long totalModels = modelRepository.countByTenantIdOrNull(tenantId);
            long modelsWithRecords = modelRepository.countModelsWithRecords(tenantId);
            log.debug("Models: total={}, withRecords={}", totalModels, modelsWithRecords);

        // Статистика по записям
        long totalRecords = recordRepository.countByTenantId(tenantId);
        long draftRecords = recordRepository.countByTenantIdAndStatus(tenantId, "draft");
        long activeRecords = recordRepository.countByTenantIdAndStatus(tenantId, "active");
        long archivedRecords = recordRepository.countByTenantIdAndStatus(tenantId, "archived");

        // Записи по моделям
        List<Object[]> recordsByModelData = recordRepository.countByTenantIdGroupByModel(tenantId);
        Map<String, Long> recordsByModel = recordsByModelData.stream()
                .collect(Collectors.toMap(
                        arr -> arr[0].toString(),
                        arr -> (Long) arr[1]
                ));

        // Статистика по источникам данных
        long totalDataSources = dataSourceRepository.countByTenantId(tenantId);
        long activeDataSources = dataSourceRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.DataSource.Status.ACTIVE);
        long errorDataSources = dataSourceRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.DataSource.Status.ERROR);

        // Статистика по raw data records
        long totalRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.PENDING) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.PROCESSING) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.PROCESSED) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.ERROR) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.SKIPPED);
        long pendingRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.PENDING);
        long processedRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.PROCESSED);
        long errorRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, com.compo.mdm.entity.RawDataRecord.Status.ERROR);

        // Статистика по маппингам
        long totalMappings = dataMappingRepository.countByTenantId(tenantId);
        long activeMappings = dataMappingRepository.countActiveByTenantId(tenantId);
        
        // Статистика по mapping executions (нужно посчитать по всем источникам)
        List<com.compo.mdm.entity.DataSource> allDataSources;
        if (tenantId != null) {
            allDataSources = dataSourceRepository.findByTenantId(tenantId);
        } else {
            allDataSources = dataSourceRepository.findAll();
        }
        long successMappings = 0;
        long errorMappings = 0;
        for (com.compo.mdm.entity.DataSource ds : allDataSources) {
            successMappings += mappingExecutionRepository.countByDataSourceIdAndStatus(ds.getId(), com.compo.mdm.entity.MappingExecution.Status.SUCCESS);
            errorMappings += mappingExecutionRepository.countByDataSourceIdAndStatus(ds.getId(), com.compo.mdm.entity.MappingExecution.Status.ERROR);
        }

        // Статистика по таксономиям
        long totalTaxonomies = taxonomyRepository.countByTenantIdOrNull(tenantId);
        long totalCategories = taxonomyCategoryRepository.countByTenantIdOrNull(tenantId);

        // Статистика по дубликатам
        long totalDuplicateGroups = duplicateGroupRepository.countByTenantIdOrNull(tenantId);
        long pendingDuplicateGroups = duplicateGroupRepository.countByTenantIdAndStatus(tenantId, DuplicateGroup.Status.PENDING);
        long mergedDuplicateGroups = duplicateGroupRepository.countByTenantIdAndStatus(tenantId, DuplicateGroup.Status.MERGED);

        // Статистика по пользователям
        long totalUsers = userRepository.countByTenantIdOrNull(tenantId);
        long activeUsers = userRepository.countActiveByTenantIdOrNull(tenantId);

        // Статистика по версиям записей
        long totalRecordVersions = recordVersionRepository.countByTenantId(tenantId);

        // Последние действия (топ 10)
        Pageable pageable = PageRequest.of(0, 10);
        List<AuditLogResponse> recentActivities = auditLogRepository.findRecentByTenantId(tenantId, pageable)
                .getContent()
                .stream()
                .map(auditLogService::toResponse)
                .collect(Collectors.toList());

        return DashboardStatsResponse.builder()
                .totalModels(totalModels)
                .modelsWithRecords(modelsWithRecords)
                .totalRecords(totalRecords)
                .draftRecords(draftRecords)
                .activeRecords(activeRecords)
                .archivedRecords(archivedRecords)
                .recordsByModel(recordsByModel)
                .totalDataSources(totalDataSources)
                .activeDataSources(activeDataSources)
                .errorDataSources(errorDataSources)
                .totalRawRecords(totalRawRecords)
                .pendingRawRecords(pendingRawRecords)
                .processedRawRecords(processedRawRecords)
                .errorRawRecords(errorRawRecords)
                .totalMappings(totalMappings)
                .activeMappings(activeMappings)
                .successMappings(successMappings)
                .errorMappings(errorMappings)
                .totalTaxonomies(totalTaxonomies)
                .totalCategories(totalCategories)
                .totalDuplicateGroups(totalDuplicateGroups)
                .pendingDuplicateGroups(pendingDuplicateGroups)
                .mergedDuplicateGroups(mergedDuplicateGroups)
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .recentActivities(recentActivities)
                .totalRecordVersions(totalRecordVersions)
                .build();
        } catch (Exception e) {
            log.error("Error getting dashboard stats", e);
            throw e;
        }
    }
}
