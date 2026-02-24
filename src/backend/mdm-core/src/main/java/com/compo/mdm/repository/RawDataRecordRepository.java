package com.compo.mdm.repository;

import com.compo.mdm.entity.RawDataRecord;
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
public interface RawDataRecordRepository extends JpaRepository<RawDataRecord, UUID> {
    
    Page<RawDataRecord> findByTenantId(UUID tenantId, Pageable pageable);
    
    Page<RawDataRecord> findByDataSourceIdAndTenantId(UUID dataSourceId, UUID tenantId, Pageable pageable);
    
    List<RawDataRecord> findByDataSourceIdAndStatus(UUID dataSourceId, RawDataRecord.Status status);
    
    List<RawDataRecord> findByTenantIdAndStatus(UUID tenantId, RawDataRecord.Status status);
    
    Page<RawDataRecord> findByTenantIdAndStatus(UUID tenantId, RawDataRecord.Status status, Pageable pageable);
    
    @Query("SELECT rdr FROM RawDataRecord rdr WHERE rdr.tenantId = :tenantId AND " +
           "rdr.status = :status AND rdr.dataSource.id = :dataSourceId")
    Page<RawDataRecord> findByTenantIdAndStatusAndDataSource(
            @Param("tenantId") UUID tenantId,
            @Param("status") RawDataRecord.Status status,
            @Param("dataSourceId") UUID dataSourceId,
            Pageable pageable
    );
    
    @Query("SELECT rdr FROM RawDataRecord rdr WHERE rdr.tenantId = :tenantId AND " +
           "(CAST(rdr.rawData AS text) LIKE %:search% OR " +
           "CAST(rdr.metadata AS text) LIKE %:search%)")
    Page<RawDataRecord> searchByTenantId(
            @Param("tenantId") UUID tenantId,
            @Param("search") String search,
            Pageable pageable
    );
    
    Optional<RawDataRecord> findByIdAndTenantId(UUID id, UUID tenantId);
    
    long countByDataSourceIdAndStatus(UUID dataSourceId, RawDataRecord.Status status);
    
    @Query("SELECT COUNT(rdr) FROM RawDataRecord rdr WHERE (:tenantId IS NULL OR rdr.tenantId = :tenantId) AND rdr.status = :status")
    long countByTenantIdAndStatus(@Param("tenantId") UUID tenantId, @Param("status") RawDataRecord.Status status);
    
    @Query("SELECT COUNT(rdr) FROM RawDataRecord rdr WHERE rdr.dataSource.id = :dataSourceId")
    long countByDataSourceId(@Param("dataSourceId") UUID dataSourceId);
}
