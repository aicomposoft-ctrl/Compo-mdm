package com.compo.mdm.repository;

import com.compo.mdm.entity.DataMapping;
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
public interface DataMappingRepository extends JpaRepository<DataMapping, UUID> {
    
    Page<DataMapping> findByTenantId(UUID tenantId, Pageable pageable);
    
    List<DataMapping> findByDataSourceIdAndTenantId(UUID dataSourceId, UUID tenantId);
    
    List<DataMapping> findByModelIdAndTenantId(UUID modelId, UUID tenantId);
    
    List<DataMapping> findByDataSourceIdAndModelIdAndTenantId(UUID dataSourceId, UUID modelId, UUID tenantId);
    
    List<DataMapping> findByTenantIdAndIsActive(UUID tenantId, Boolean isActive);
    
    @Query("SELECT dm FROM DataMapping dm WHERE dm.tenantId = :tenantId AND " +
           "(LOWER(dm.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(dm.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<DataMapping> searchByTenantId(@Param("tenantId") UUID tenantId, 
                                       @Param("search") String search, 
                                       Pageable pageable);
    
    Optional<DataMapping> findByIdAndTenantId(UUID id, UUID tenantId);
    
    boolean existsByTenantIdAndDataSourceIdAndName(UUID tenantId, UUID dataSourceId, String name);

    @Query("SELECT COUNT(dm) FROM DataMapping dm WHERE (:tenantId IS NULL OR dm.tenantId = :tenantId)")
    long countByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(dm) FROM DataMapping dm WHERE (:tenantId IS NULL OR dm.tenantId = :tenantId) AND dm.isActive = true")
    long countActiveByTenantId(@Param("tenantId") UUID tenantId);
}
