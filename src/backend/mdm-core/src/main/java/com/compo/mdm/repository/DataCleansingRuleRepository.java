package com.compo.mdm.repository;

import com.compo.mdm.entity.DataCleansingRule;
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
public interface DataCleansingRuleRepository extends JpaRepository<DataCleansingRule, UUID> {
    
    Page<DataCleansingRule> findByTenantId(UUID tenantId, Pageable pageable);
    
    List<DataCleansingRule> findByTenantIdAndIsActiveOrderByPriorityAsc(UUID tenantId, Boolean isActive);
    
    List<DataCleansingRule> findByModelIdAndTenantIdAndIsActiveOrderByPriorityAsc(UUID modelId, UUID tenantId, Boolean isActive);
    
    List<DataCleansingRule> findByDataSourceIdAndTenantIdAndIsActiveOrderByPriorityAsc(UUID dataSourceId, UUID tenantId, Boolean isActive);
    
    List<DataCleansingRule> findByModelIdAndDataSourceIdAndTenantIdAndIsActiveOrderByPriorityAsc(
            UUID modelId, UUID dataSourceId, UUID tenantId, Boolean isActive
    );
    
    @Query("SELECT dcr FROM DataCleansingRule dcr WHERE dcr.tenantId = :tenantId AND " +
           "(LOWER(dcr.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(dcr.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<DataCleansingRule> searchByTenantId(@Param("tenantId") UUID tenantId, 
                                              @Param("search") String search, 
                                              Pageable pageable);
    
    Optional<DataCleansingRule> findByIdAndTenantId(UUID id, UUID tenantId);
}
