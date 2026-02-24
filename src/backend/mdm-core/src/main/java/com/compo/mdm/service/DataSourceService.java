package com.compo.mdm.service;

import com.compo.mdm.dto.CreateDataSourceRequest;
import com.compo.mdm.dto.DataSourceMonitoringResponse;
import com.compo.mdm.dto.DataSourceResponse;
import com.compo.mdm.dto.IntegrationMonitoringSummaryResponse;
import com.compo.mdm.dto.UpdateDataSourceRequest;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.MappingExecution;
import com.compo.mdm.entity.RawDataRecord;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.DataSourceRepository;
import com.compo.mdm.repository.MappingExecutionRepository;
import com.compo.mdm.repository.RawDataRecordRepository;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataSourceService {

    private final DataSourceRepository dataSourceRepository;
    private final RawDataRecordRepository rawDataRecordRepository;
    private final MappingExecutionRepository mappingExecutionRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public DataSourceResponse createDataSource(CreateDataSourceRequest request, UUID userId) {
        log.debug("Creating data source: {}", request.getName());

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        if (request.getTenantId() != null) {
            tenantId = request.getTenantId();
        }

        // Проверка уникальности имени
        if (dataSourceRepository.existsByNameAndTenantId(request.getName(), tenantId)) {
            throw new ValidationException("Источник данных с таким именем уже существует");
        }

        String connectionConfigJson = null;
        String metadataJson = null;
        try {
            if (request.getConnectionConfig() != null) {
                connectionConfigJson = objectMapper.writeValueAsString(request.getConnectionConfig());
            }
            if (request.getMetadata() != null) {
                metadataJson = objectMapper.writeValueAsString(request.getMetadata());
            }
        } catch (Exception e) {
            log.error("Failed to serialize data source config/metadata for '{}': {}", request.getName(), e.getMessage(), e);
            throw new RuntimeException("Не удалось сериализовать конфигурацию/метаданные источника данных", e);
        }

        DataSource dataSource = DataSource.builder()
                .name(request.getName())
                .description(request.getDescription())
                .sourceType(request.getSourceType())
                .connectionConfig(connectionConfigJson)
                .metadata(metadataJson)
                .status(DataSource.Status.INACTIVE)
                .syncSchedule(request.getSyncSchedule())
                .tenantId(tenantId)
                .createdBy(userId)
                .build();

        dataSource = dataSourceRepository.save(dataSource);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.DATA_SOURCE,
                dataSource.getId(),
                dataSource.getName(),
                null,
                null
        );

        log.info("Data source created: {} (id: {})", dataSource.getName(), dataSource.getId());
        return DataSourceResponse.fromEntity(dataSource, objectMapper);
    }

    @Transactional
    public DataSourceResponse updateDataSource(UUID id, UpdateDataSourceRequest request, UUID userId) {
        log.debug("Updating data source: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + id));

        if (request.getName() != null) {
            // Проверка уникальности имени (если изменилось)
            if (!dataSource.getName().equals(request.getName()) &&
                dataSourceRepository.existsByNameAndTenantId(request.getName(), tenantId)) {
                throw new ValidationException("Источник данных с таким именем уже существует");
            }
            dataSource.setName(request.getName());
        }

        if (request.getDescription() != null) {
            dataSource.setDescription(request.getDescription());
        }

        if (request.getSourceType() != null) {
            dataSource.setSourceType(request.getSourceType());
        }

        if (request.getConnectionConfig() != null) {
            try {
                String connectionConfigJson = objectMapper.writeValueAsString(request.getConnectionConfig());
                dataSource.setConnectionConfig(connectionConfigJson);
            } catch (Exception e) {
                log.error("Failed to serialize connectionConfig for data source '{}': {}", dataSource.getName(), e.getMessage(), e);
                throw new RuntimeException("Не удалось сериализовать конфигурацию источника данных", e);
            }
        }

        if (request.getMetadata() != null) {
            try {
                String metadataJson = objectMapper.writeValueAsString(request.getMetadata());
                dataSource.setMetadata(metadataJson);
            } catch (Exception e) {
                log.error("Failed to serialize metadata for data source '{}': {}", dataSource.getName(), e.getMessage(), e);
                throw new RuntimeException("Не удалось сериализовать метаданные источника данных", e);
            }
        }

        if (request.getStatus() != null) {
            dataSource.setStatus(request.getStatus());
        }

        if (request.getSyncSchedule() != null) {
            dataSource.setSyncSchedule(request.getSyncSchedule());
        }

        if (request.getTenantId() != null) {
            dataSource.setTenantId(request.getTenantId());
        }

        dataSource.setUpdatedBy(userId);
        dataSource = dataSourceRepository.save(dataSource);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.UPDATE,
                com.compo.mdm.entity.AuditLog.EntityType.DATA_SOURCE,
                dataSource.getId(),
                dataSource.getName(),
                null,
                null
        );

        log.info("Data source updated: {} (id: {})", dataSource.getName(), dataSource.getId());
        return DataSourceResponse.fromEntity(dataSource, objectMapper);
    }

    @Transactional(readOnly = true)
    public DataSourceResponse getDataSource(UUID id) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + id));
        return DataSourceResponse.fromEntity(dataSource, objectMapper);
    }

    @Transactional(readOnly = true)
    public Page<DataSourceResponse> getAllDataSources(Pageable pageable, String search) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        Page<DataSource> dataSources;
        
        if (search != null && !search.trim().isEmpty()) {
            dataSources = dataSourceRepository.searchByTenantId(tenantId, search.trim(), pageable);
        } else {
            dataSources = dataSourceRepository.findByTenantId(tenantId, pageable);
        }
        
        return dataSources.map(ds -> DataSourceResponse.fromEntity(ds, objectMapper));
    }

    @Transactional(readOnly = true)
    public List<DataSourceResponse> getDataSourcesByStatus(DataSource.Status status) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataSource> dataSources = dataSourceRepository.findByTenantIdAndStatus(tenantId, status);
        return dataSources.stream()
                .map(ds -> DataSourceResponse.fromEntity(ds, objectMapper))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DataSourceResponse> getDataSourcesByType(DataSource.SourceType sourceType) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataSource> dataSources = dataSourceRepository.findByTenantIdAndSourceType(tenantId, sourceType);
        return dataSources.stream()
                .map(ds -> DataSourceResponse.fromEntity(ds, objectMapper))
                .toList();
    }

    @Transactional
    public void deleteDataSource(UUID id, UUID userId) {
        log.debug("Deleting data source: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + id));

        String name = dataSource.getName();
        dataSourceRepository.delete(dataSource);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.DELETE,
                com.compo.mdm.entity.AuditLog.EntityType.DATA_SOURCE,
                id,
                name,
                null,
                null
        );

        log.info("Data source deleted: {} (id: {})", name, id);
    }

    @Transactional
    public DataSourceResponse updateStatus(UUID id, DataSource.Status status, UUID userId) {
        log.debug("Updating data source status: {} -> {}", id, status);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + id));

        dataSource.setStatus(status);
        dataSource.setUpdatedBy(userId);
        dataSource = dataSourceRepository.save(dataSource);

        log.info("Data source status updated: {} -> {} (id: {})", dataSource.getName(), status, id);
        return DataSourceResponse.fromEntity(dataSource, objectMapper);
    }

    @Transactional(readOnly = true)
    public DataSourceMonitoringResponse getDataSourceMonitoring(UUID dataSourceId) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(dataSourceId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + dataSourceId));

        // Статистика по raw data records
        long totalRawRecords = rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PENDING) +
                              rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PROCESSING) +
                              rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PROCESSED) +
                              rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.ERROR) +
                              rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.SKIPPED);
        
        long pendingRecords = rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PENDING);
        long processingRecords = rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PROCESSING);
        long processedRecords = rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PROCESSED);
        long errorRecords = rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.ERROR);
        long skippedRecords = rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.SKIPPED);

        // Статистика по mapping executions
        long totalMappings = mappingExecutionRepository.countByDataSourceId(dataSourceId);
        long pendingMappings = mappingExecutionRepository.countByDataSourceIdAndStatus(dataSourceId, MappingExecution.Status.PENDING);
        long successMappings = mappingExecutionRepository.countByDataSourceIdAndStatus(dataSourceId, MappingExecution.Status.SUCCESS);
        long errorMappings = mappingExecutionRepository.countByDataSourceIdAndStatus(dataSourceId, MappingExecution.Status.ERROR);

        // Находим последнюю ошибку
        List<RawDataRecord> errorRecordsList = rawDataRecordRepository.findByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.ERROR);
        String lastErrorMessage = null;
        LocalDateTime lastErrorAt = null;
        if (!errorRecordsList.isEmpty()) {
            RawDataRecord lastError = errorRecordsList.stream()
                    .max((r1, r2) -> {
                        if (r1.getUpdatedAt() == null && r2.getUpdatedAt() == null) return 0;
                        if (r1.getUpdatedAt() == null) return -1;
                        if (r2.getUpdatedAt() == null) return 1;
                        return r1.getUpdatedAt().compareTo(r2.getUpdatedAt());
                    })
                    .orElse(null);
            if (lastError != null) {
                lastErrorMessage = lastError.getErrorMessage();
                lastErrorAt = lastError.getUpdatedAt();
            }
        }

        // Находим время последней успешной обработки
        List<RawDataRecord> processedRecordsList = rawDataRecordRepository.findByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PROCESSED);
        LocalDateTime lastSuccessfulProcessAt = null;
        if (!processedRecordsList.isEmpty()) {
            lastSuccessfulProcessAt = processedRecordsList.stream()
                    .filter(r -> r.getProcessedAt() != null)
                    .map(RawDataRecord::getProcessedAt)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);
        }

        return DataSourceMonitoringResponse.builder()
                .dataSourceId(dataSource.getId())
                .dataSourceName(dataSource.getName())
                .status(dataSource.getStatus().name())
                .lastSyncAt(dataSource.getLastSyncAt())
                .syncSchedule(dataSource.getSyncSchedule())
                .totalRawRecords(totalRawRecords)
                .pendingRecords(pendingRecords)
                .processingRecords(processingRecords)
                .processedRecords(processedRecords)
                .errorRecords(errorRecords)
                .skippedRecords(skippedRecords)
                .totalMappings(totalMappings)
                .pendingMappings(pendingMappings)
                .successMappings(successMappings)
                .errorMappings(errorMappings)
                .lastErrorMessage(lastErrorMessage)
                .lastErrorAt(lastErrorAt)
                .lastSuccessfulProcessAt(lastSuccessfulProcessAt)
                .build();
    }

    @Transactional(readOnly = true)
    public IntegrationMonitoringSummaryResponse getIntegrationMonitoringSummary() {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<DataSource> allDataSources = dataSourceRepository.findByTenantId(tenantId);

        int totalDataSources = allDataSources.size();
        int activeDataSources = (int) allDataSources.stream()
                .filter(ds -> ds.getStatus() == DataSource.Status.ACTIVE)
                .count();
        int inactiveDataSources = (int) allDataSources.stream()
                .filter(ds -> ds.getStatus() == DataSource.Status.INACTIVE)
                .count();
        int errorDataSources = (int) allDataSources.stream()
                .filter(ds -> ds.getStatus() == DataSource.Status.ERROR)
                .count();
        int pausedDataSources = (int) allDataSources.stream()
                .filter(ds -> ds.getStatus() == DataSource.Status.PAUSED)
                .count();

        // Общая статистика по raw records
        long totalRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.PENDING) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.PROCESSING) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.PROCESSED) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.ERROR) +
                              rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.SKIPPED);
        long pendingRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.PENDING);
        long processedRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.PROCESSED);
        long errorRawRecords = rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.ERROR);

        // Общая статистика по mappings (нужно будет добавить метод в репозиторий)
        long totalMappings = 0;
        long successMappings = 0;
        long errorMappings = 0;
        for (DataSource ds : allDataSources) {
            totalMappings += mappingExecutionRepository.countByDataSourceId(ds.getId());
            successMappings += mappingExecutionRepository.countByDataSourceIdAndStatus(ds.getId(), MappingExecution.Status.SUCCESS);
            errorMappings += mappingExecutionRepository.countByDataSourceIdAndStatus(ds.getId(), MappingExecution.Status.ERROR);
        }

        // Мониторинг по каждому источнику
        List<DataSourceMonitoringResponse> dataSourcesMonitoring = allDataSources.stream()
                .map(ds -> getDataSourceMonitoring(ds.getId()))
                .collect(Collectors.toList());

        return IntegrationMonitoringSummaryResponse.builder()
                .totalDataSources(totalDataSources)
                .activeDataSources(activeDataSources)
                .inactiveDataSources(inactiveDataSources)
                .errorDataSources(errorDataSources)
                .pausedDataSources(pausedDataSources)
                .totalRawRecords(totalRawRecords)
                .pendingRawRecords(pendingRawRecords)
                .processedRawRecords(processedRawRecords)
                .errorRawRecords(errorRawRecords)
                .totalMappings(totalMappings)
                .successMappings(successMappings)
                .errorMappings(errorMappings)
                .dataSources(dataSourcesMonitoring)
                .build();
    }
}
