package com.compo.mdm.repository;

import com.compo.mdm.entity.TaxonomyCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaxonomyCategoryRepository extends JpaRepository<TaxonomyCategory, UUID> {
    List<TaxonomyCategory> findByTaxonomyId(UUID taxonomyId);
    List<TaxonomyCategory> findByTaxonomyIdAndParentIdIsNull(UUID taxonomyId);
    List<TaxonomyCategory> findByParentId(UUID parentId);
    Optional<TaxonomyCategory> findByTaxonomyIdAndName(UUID taxonomyId, String name);
    boolean existsByTaxonomyIdAndName(UUID taxonomyId, String name);
    List<TaxonomyCategory> findByPathStartingWith(String pathPrefix);

    @Query("SELECT COUNT(tc) FROM TaxonomyCategory tc WHERE tc.taxonomy.tenantId = :tenantId OR tc.taxonomy.tenantId IS NULL")
    long countByTenantIdOrNull(@Param("tenantId") UUID tenantId);
}
