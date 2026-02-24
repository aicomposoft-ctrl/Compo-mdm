package com.compo.mdm.service;

import com.compo.mdm.dto.MappingExecutionResponse;
import com.compo.mdm.entity.DataMapping;
import com.compo.mdm.entity.MappingExecution;
import com.compo.mdm.entity.RawDataRecord;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.repository.DataMappingRepository;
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

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MappingExecutionService {

    private final MappingExecutionRepository mappingExecutionRepository;
    private final DataMappingRepository dataMappingRepository;
    private final RawDataRecordRepository rawDataRecordRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public MappingExecutionResponse getMappingExecution(UUID id) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        MappingExecution execution = mappingExecutionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Выполнение маппинга не найдено: " + id));
        return MappingExecutionResponse.fromEntity(execution, objectMapper);
    }

    @Transactional(readOnly = true)
    public Page<MappingExecutionResponse> getAllMappingExecutions(
            Pageable pageable,
            UUID mappingId,
            MappingExecution.Status status
    ) {
        UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);
        Page<MappingExecution> executions;

        if (mappingId != null && status != null) {
            executions = mappingExecutionRepository.findByTenantIdAndMappingIdAndStatus(
                    tenantId, mappingId, status, pageable
            );
        } else if (mappingId != null) {
            executions = mappingExecutionRepository.findByMappingIdAndTenantId(mappingId, tenantId, pageable);
        } else {
            executions = mappingExecutionRepository.findByTenantId(tenantId, pageable);
        }

        return executions.map(e -> MappingExecutionResponse.fromEntity(e, objectMapper));
    }

    @Transactional(readOnly = true)
    public List<MappingExecutionResponse> getMappingExecutionsByStatus(UUID mappingId, MappingExecution.Status status) {
        List<MappingExecution> executions = mappingExecutionRepository.findByMappingIdAndStatus(mappingId, status);
        return executions.stream()
                .map(e -> MappingExecutionResponse.fromEntity(e, objectMapper))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MappingExecutionResponse> getMappingExecutionsByRawDataRecord(UUID rawDataRecordId) {
        List<MappingExecution> executions = mappingExecutionRepository.findByRawDataRecordId(rawDataRecordId);
        return executions.stream()
                .map(e -> MappingExecutionResponse.fromEntity(e, objectMapper))
                .toList();
    }

    @Transactional(readOnly = true)
    public long getExecutionCountByStatus(UUID mappingId, MappingExecution.Status status) {
        return mappingExecutionRepository.countByMappingIdAndStatus(mappingId, status);
    }
}
