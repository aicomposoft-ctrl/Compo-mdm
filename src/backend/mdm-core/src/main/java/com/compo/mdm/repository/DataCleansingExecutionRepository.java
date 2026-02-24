package com.compo.mdm.repository;

import com.compo.mdm.entity.DataCleansingExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DataCleansingExecutionRepository extends JpaRepository<DataCleansingExecution, UUID> {
    
    Page<DataCleansingExecution> findByTenantId(UUID tenantId, Pageable pageable);
    
    Page<DataCleansingExecution> findByCleansingRuleIdAndTenantId(UUID cleansingRuleId, UUID tenantId, Pageable pageable);
    
    List<DataCleansingExecution> findByRawDataRecordId(UUID rawDataRecordId);
    
    List<DataCleansingExecution> findByMappingExecutionId(UUID mappingExecutionId);
    
    Optional<DataCleansingExecution> findByIdAndTenantId(UUID id, UUID tenantId);
}
