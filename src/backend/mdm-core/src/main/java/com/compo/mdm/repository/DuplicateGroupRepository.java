package com.compo.mdm.repository;

import com.compo.mdm.entity.DuplicateGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DuplicateGroupRepository extends JpaRepository<DuplicateGroup, UUID> {
    Page<DuplicateGroup> findByModelIdOrderByCreatedAtDesc(UUID modelId, Pageable pageable);
    Page<DuplicateGroup> findByModelIdAndStatusOrderByCreatedAtDesc(UUID modelId, DuplicateGroup.Status status, Pageable pageable);

    @Query("SELECT COUNT(dg) FROM DuplicateGroup dg WHERE (:tenantId IS NULL OR dg.model.tenantId = :tenantId OR dg.model.tenantId IS NULL)")
    long countByTenantIdOrNull(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(dg) FROM DuplicateGroup dg WHERE (:tenantId IS NULL OR dg.model.tenantId = :tenantId OR dg.model.tenantId IS NULL) AND dg.status = :status")
    long countByTenantIdAndStatus(@Param("tenantId") UUID tenantId, @Param("status") DuplicateGroup.Status status);
}
