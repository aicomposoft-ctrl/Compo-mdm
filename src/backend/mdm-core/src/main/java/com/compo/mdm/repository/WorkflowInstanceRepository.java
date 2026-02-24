package com.compo.mdm.repository;

import com.compo.mdm.entity.WorkflowInstance;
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
public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, UUID> {
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.record.id = :recordId " +
           "AND wi.status IN ('PENDING', 'IN_PROGRESS')")
    Optional<WorkflowInstance> findActiveByRecordId(@Param("recordId") UUID recordId);
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.record.id = :recordId " +
           "ORDER BY wi.createdAt DESC")
    List<WorkflowInstance> findByRecordIdOrderByCreatedAtDesc(@Param("recordId") UUID recordId);
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.workflow.id = :workflowId " +
           "AND wi.status IN ('PENDING', 'IN_PROGRESS')")
    List<WorkflowInstance> findActiveByWorkflowId(@Param("workflowId") UUID workflowId);
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.record.id = :recordId " +
           "AND wi.status IN ('APPROVED', 'REJECTED', 'CANCELLED') " +
           "ORDER BY wi.createdAt DESC")
    List<WorkflowInstance> findCompletedByRecordId(@Param("recordId") UUID recordId);
    
    @Query(value = "SELECT wi FROM WorkflowInstance wi " +
           "JOIN wi.workflow.steps ws " +
           "WHERE wi.status IN ('PENDING', 'IN_PROGRESS') " +
           "AND ws.stepOrder = wi.currentStep " +
           "AND ws.role.id IN :roleIds")
    Page<WorkflowInstance> findPendingByRoleIds(@Param("roleIds") List<UUID> roleIds, Pageable pageable);
}
