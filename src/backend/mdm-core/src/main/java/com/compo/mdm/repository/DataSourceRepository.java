package com.compo.mdm.repository;

import com.compo.mdm.entity.DataSource;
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
public interface DataSourceRepository extends JpaRepository<DataSource, UUID> {
    
    Page<DataSource> findByTenantId(UUID tenantId, Pageable pageable);
    
    @Query("SELECT ds FROM DataSource ds WHERE ds.tenantId = :tenantId")
    List<DataSource> findByTenantId(@Param("tenantId") UUID tenantId);
    
    List<DataSource> findByTenantIdAndStatus(UUID tenantId, DataSource.Status status);
    
    List<DataSource> findByTenantIdAndSourceType(UUID tenantId, DataSource.SourceType sourceType);
    
    @Query("SELECT ds FROM DataSource ds WHERE ds.tenantId = :tenantId AND " +
           "(LOWER(ds.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(ds.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<DataSource> searchByTenantId(@Param("tenantId") UUID tenantId, 
                                       @Param("search") String search, 
                                       Pageable pageable);
    
    Optional<DataSource> findByIdAndTenantId(UUID id, UUID tenantId);
    
    boolean existsByNameAndTenantId(String name, UUID tenantId);

    @Query("SELECT COUNT(ds) FROM DataSource ds WHERE (:tenantId IS NULL OR ds.tenantId = :tenantId)")
    long countByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(ds) FROM DataSource ds WHERE (:tenantId IS NULL OR ds.tenantId = :tenantId) AND ds.status = :status")
    long countByTenantIdAndStatus(@Param("tenantId") UUID tenantId, @Param("status") DataSource.Status status);
}
