package com.compo.mdm.repository;

import com.compo.mdm.entity.Record;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RecordRepository extends JpaRepository<Record, UUID> {

    List<Record> findByModelId(UUID modelId);

    @Query("SELECT r FROM Record r WHERE r.model.id = :modelId AND r.status != 'deleted'")
    List<Record> findActiveByModelId(@Param("modelId") UUID modelId);

    @Query("SELECT r FROM Record r WHERE r.model.id = :modelId AND CAST(r.data AS string) LIKE %:value%")
    List<Record> findByModelIdAndDataContaining(@Param("modelId") UUID modelId, @Param("value") String value);

    // Проверка уникальности значения атрибута
    @Query(value = "SELECT * FROM records WHERE model_id = :modelId AND data->>:attributeName = :value", nativeQuery = true)
    Optional<Record> findByModelIdAndAttributeValue(
            @Param("modelId") UUID modelId,
            @Param("attributeName") String attributeName,
            @Param("value") String value
    );

    @Query("SELECT COUNT(r) FROM Record r WHERE (:tenantId IS NULL OR r.tenantId = :tenantId)")
    long countByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(r) FROM Record r WHERE (:tenantId IS NULL OR r.tenantId = :tenantId) AND r.status = :status")
    long countByTenantIdAndStatus(@Param("tenantId") UUID tenantId, @Param("status") String status);

    @Query("SELECT r.model.id, COUNT(r) FROM Record r WHERE (:tenantId IS NULL OR r.tenantId = :tenantId) GROUP BY r.model.id")
    List<Object[]> countByTenantIdGroupByModel(@Param("tenantId") UUID tenantId);
}
