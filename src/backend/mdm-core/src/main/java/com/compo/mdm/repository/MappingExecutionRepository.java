package com.compo.mdm.repository;

import com.compo.mdm.entity.MappingExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MappingExecutionRepository extends JpaRepository<MappingExecution, UUID> {
    
    Page<MappingExecution> findByTenantId(UUID tenantId, Pageable pageable);
    
    Page<MappingExecution> findByMappingIdAndTenantId(UUID mappingId, UUID tenantId, Pageable pageable);
    
    List<MappingExecution> findByMappingIdAndStatus(UUID mappingId, MappingExecution.Status status);
    
    List<MappingExecution> findByRawDataRecordId(UUID rawDataRecordId);
    
    @Query("SELECT me FROM MappingExecution me WHERE me.tenantId = :tenantId AND " +
           "me.mapping.id = :mappingId AND me.status = :status")
    Page<MappingExecution> findByTenantIdAndMappingIdAndStatus(
            @Param("tenantId") UUID tenantId,
            @Param("mappingId") UUID mappingId,
            @Param("status") MappingExecution.Status status,
            Pageable pageable
    );
    
    Optional<MappingExecution> findByIdAndTenantId(UUID id, UUID tenantId);
    
    long countByMappingIdAndStatus(UUID mappingId, MappingExecution.Status status);
    
    @Query("SELECT COUNT(me) FROM MappingExecution me WHERE me.mapping.dataSource.id = :dataSourceId AND me.status = :status")
    long countByDataSourceIdAndStatus(@Param("dataSourceId") UUID dataSourceId, @Param("status") MappingExecution.Status status);
    
    @Query("SELECT COUNT(me) FROM MappingExecution me WHERE me.mapping.dataSource.id = :dataSourceId")
    long countByDataSourceId(@Param("dataSourceId") UUID dataSourceId);
}
