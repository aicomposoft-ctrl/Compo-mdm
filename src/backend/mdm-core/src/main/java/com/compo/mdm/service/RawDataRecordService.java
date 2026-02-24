package com.compo.mdm.service;

import com.compo.mdm.dto.CreateRawDataRecordRequest;
import com.compo.mdm.dto.RawDataRecordResponse;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.entity.RawDataRecord;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.repository.DataSourceRepository;
import com.compo.mdm.repository.RawDataRecordRepository;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RawDataRecordService {

    private final RawDataRecordRepository rawDataRecordRepository;
    private final DataSourceRepository dataSourceRepository;
    private final com.compo.mdm.repository.RecordRepository recordRepository;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public RawDataRecordResponse createRawDataRecord(CreateRawDataRecordRequest request, UUID userId) {
        log.debug("Creating raw data record for data source: {}", request.getDataSourceId());

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        if (request.getTenantId() != null) {
            tenantId = request.getTenantId();
        }

        DataSource dataSource = dataSourceRepository.findByIdAndTenantId(request.getDataSourceId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Источник данных не найден: " + request.getDataSourceId()));

        String rawDataJson = null;
        String metadataJson = null;
        try {
            if (request.getRawData() != null) {
                rawDataJson = objectMapper.writeValueAsString(request.getRawData());
            }
            if (request.getMetadata() != null) {
                metadataJson = objectMapper.writeValueAsString(request.getMetadata());
            }
        } catch (Exception e) {
            log.error("Failed to serialize rawData/metadata for raw record from source '{}': {}", dataSource.getName(), e.getMessage(), e);
            throw new RuntimeException("Не удалось сериализовать исходные данные/метаданные raw record", e);
        }

        RawDataRecord record = RawDataRecord.builder()
                .dataSource(dataSource)
                .rawData(rawDataJson)
                .metadata(metadataJson)
                .status(RawDataRecord.Status.PENDING)
                .tenantId(tenantId)
                .build();

        record = rawDataRecordRepository.save(record);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.RECORD, // TODO: добавить RAW_DATA_RECORD в EntityType
                record.getId(),
                "Raw data record from " + dataSource.getName(),
                null,
                null
        );

        log.info("Raw data record created: {} (id: {})", record.getId(), record.getId());
        return RawDataRecordResponse.fromEntity(record, objectMapper);
    }

    @Transactional(readOnly = true)
    public RawDataRecordResponse getRawDataRecord(UUID id) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        RawDataRecord record = rawDataRecordRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись необработанных данных не найдена: " + id));
        return RawDataRecordResponse.fromEntity(record, objectMapper);
    }

    @Transactional(readOnly = true)
    public Page<RawDataRecordResponse> getAllRawDataRecords(
            Pageable pageable,
            UUID dataSourceId,
            RawDataRecord.Status status,
            String search
    ) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        Page<RawDataRecord> records;

        if (dataSourceId != null && status != null) {
            records = rawDataRecordRepository.findByTenantIdAndStatusAndDataSource(
                    tenantId, status, dataSourceId, pageable
            );
        } else if (dataSourceId != null) {
            records = rawDataRecordRepository.findByDataSourceIdAndTenantId(dataSourceId, tenantId, pageable);
        } else if (status != null) {
            records = rawDataRecordRepository.findByTenantIdAndStatus(tenantId, status, pageable);
        } else if (search != null && !search.trim().isEmpty()) {
            records = rawDataRecordRepository.searchByTenantId(tenantId, search.trim(), pageable);
        } else {
            records = rawDataRecordRepository.findByTenantId(tenantId, pageable);
        }

        return records.map(record -> RawDataRecordResponse.fromEntity(record, objectMapper));
    }

    @Transactional(readOnly = true)
    public List<RawDataRecordResponse> getRawDataRecordsByDataSource(UUID dataSourceId) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        List<RawDataRecord> records = rawDataRecordRepository.findByDataSourceIdAndStatus(
                dataSourceId, RawDataRecord.Status.PENDING
        );
        return records.stream()
                .map(record -> RawDataRecordResponse.fromEntity(record, objectMapper))
                .toList();
    }

    @Transactional
    public RawDataRecordResponse updateStatus(
            UUID id,
            RawDataRecord.Status status,
            String errorMessage,
            UUID processedRecordId,
            UUID userId
    ) {
        log.debug("Updating raw data record status: {} -> {}", id, status);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        RawDataRecord record = rawDataRecordRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись необработанных данных не найдена: " + id));

        record.setStatus(status);
        if (errorMessage != null) {
            record.setErrorMessage(errorMessage);
        }
        if (status == RawDataRecord.Status.PROCESSED) {
            record.setProcessedAt(java.time.LocalDateTime.now());
            if (processedRecordId != null) {
                com.compo.mdm.entity.Record processedRecord = recordRepository.findById(processedRecordId)
                        .orElse(null);
                if (processedRecord != null) {
                    record.setProcessedRecord(processedRecord);
                }
            }
        }

        record = rawDataRecordRepository.save(record);

        log.info("Raw data record status updated: {} -> {} (id: {})", record.getId(), status, id);
        return RawDataRecordResponse.fromEntity(record, objectMapper);
    }

    @Transactional
    public void deleteRawDataRecord(UUID id, UUID userId) {
        log.debug("Deleting raw data record: {}", id);

        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        RawDataRecord record = rawDataRecordRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись необработанных данных не найдена: " + id));

        rawDataRecordRepository.delete(record);

        // Логирование
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.DELETE,
                com.compo.mdm.entity.AuditLog.EntityType.RECORD, // TODO: добавить RAW_DATA_RECORD в EntityType
                id,
                "Raw data record",
                null,
                null
        );

        log.info("Raw data record deleted: {}", id);
    }

    @Transactional(readOnly = true)
    public long getPendingCount(UUID dataSourceId) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        if (dataSourceId != null) {
            return rawDataRecordRepository.countByDataSourceIdAndStatus(dataSourceId, RawDataRecord.Status.PENDING);
        }
        return rawDataRecordRepository.countByTenantIdAndStatus(tenantId, RawDataRecord.Status.PENDING);
    }
}
