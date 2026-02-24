package com.compo.mdm.repository;

import com.compo.mdm.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            AuditLog.EntityType entityType,
            UUID entityId,
            Pageable pageable
    );

    Page<AuditLog> findByUserIdOrderByCreatedAtDesc(
            UUID userId,
            Pageable pageable
    );

    Page<AuditLog> findByModelIdOrderByCreatedAtDesc(
            UUID modelId,
            Pageable pageable
    );

    Page<AuditLog> findByEntityTypeOrderByCreatedAtDesc(
            AuditLog.EntityType entityType,
            Pageable pageable
    );

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:entityType IS NULL OR a.entityType = :entityType) AND " +
           "(:entityId IS NULL OR a.entityId = :entityId) AND " +
           "(:userId IS NULL OR a.userId = :userId) AND " +
           "(:modelId IS NULL OR a.modelId = :modelId) AND " +
           "(:actionType IS NULL OR a.actionType = :actionType) AND " +
           "(:startDate IS NULL OR a.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR a.createdAt <= :endDate) " +
           "ORDER BY a.createdAt DESC")
    Page<AuditLog> search(
            @Param("entityType") AuditLog.EntityType entityType,
            @Param("entityId") UUID entityId,
            @Param("userId") UUID userId,
            @Param("modelId") UUID modelId,
            @Param("actionType") AuditLog.ActionType actionType,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );

    @Query("SELECT a FROM AuditLog a WHERE a.entityType = :entityType AND a.entityId = :entityId " +
           "ORDER BY a.createdAt DESC")
    List<AuditLog> findEntityHistory(
            @Param("entityType") AuditLog.EntityType entityType,
            @Param("entityId") UUID entityId
    );

    @Query("SELECT a FROM AuditLog a WHERE (:tenantId IS NULL OR a.tenantId = :tenantId) ORDER BY a.createdAt DESC")
    Page<AuditLog> findRecentByTenantId(@Param("tenantId") UUID tenantId, Pageable pageable);
}
