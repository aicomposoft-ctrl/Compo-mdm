package com.compo.mdm.repository;

import com.compo.mdm.entity.Taxonomy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaxonomyRepository extends JpaRepository<Taxonomy, UUID> {
    List<Taxonomy> findByModelId(UUID modelId);
    Optional<Taxonomy> findByNameAndTenantId(String name, UUID tenantId);
    boolean existsByNameAndTenantId(String name, UUID tenantId);

    @Query("SELECT COUNT(t) FROM Taxonomy t WHERE t.tenantId = :tenantId OR t.tenantId IS NULL")
    long countByTenantIdOrNull(@Param("tenantId") UUID tenantId);
}
