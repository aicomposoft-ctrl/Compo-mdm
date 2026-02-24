package com.compo.mdm.repository;

import com.compo.mdm.entity.Model;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ModelRepository extends JpaRepository<Model, UUID> {

    Optional<Model> findByName(String name);

    @Query("SELECT m FROM Model m WHERE m.tenantId = :tenantId")
    List<Model> findByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT m FROM Model m WHERE (m.tenantId = :tenantId OR m.tenantId IS NULL)")
    List<Model> findAllByTenantIdOrNull(@Param("tenantId") UUID tenantId);

    boolean existsByNameAndTenantId(String name, UUID tenantId);

    @Query("SELECT COUNT(m) FROM Model m WHERE m.tenantId = :tenantId OR m.tenantId IS NULL")
    long countByTenantIdOrNull(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(DISTINCT r.model.id) FROM Record r WHERE (:tenantId IS NULL OR r.tenantId = :tenantId)")
    long countModelsWithRecords(@Param("tenantId") UUID tenantId);
}
