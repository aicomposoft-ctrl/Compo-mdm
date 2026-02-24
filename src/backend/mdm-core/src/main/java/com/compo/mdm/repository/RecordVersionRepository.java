package com.compo.mdm.repository;

import com.compo.mdm.entity.RecordVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RecordVersionRepository extends JpaRepository<RecordVersion, UUID> {

    List<RecordVersion> findByRecordIdOrderByVersionDesc(UUID recordId);

    Optional<RecordVersion> findByRecordIdAndVersion(UUID recordId, Integer version);

    @Query("SELECT MAX(rv.version) FROM RecordVersion rv WHERE rv.record.id = :recordId")
    Integer findMaxVersionByRecordId(@Param("recordId") UUID recordId);

    @Query("SELECT COUNT(rv) FROM RecordVersion rv WHERE (:tenantId IS NULL OR rv.record.tenantId = :tenantId)")
    long countByTenantId(@Param("tenantId") UUID tenantId);
}
