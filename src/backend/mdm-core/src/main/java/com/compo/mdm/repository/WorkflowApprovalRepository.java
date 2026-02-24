package com.compo.mdm.repository;

import com.compo.mdm.entity.WorkflowApproval;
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
public interface WorkflowApprovalRepository extends JpaRepository<WorkflowApproval, UUID> {
    
    List<WorkflowApproval> findByInstanceId(UUID instanceId);
    
    @Query("SELECT wa FROM WorkflowApproval wa WHERE wa.instance.id = :instanceId " +
           "ORDER BY wa.approvedAt ASC")
    List<WorkflowApproval> findByInstanceIdOrderByApprovedAt(@Param("instanceId") UUID instanceId);
    
    @Query("SELECT wa FROM WorkflowApproval wa WHERE wa.instance.id = :instanceId " +
           "AND wa.step.id = :stepId")
    Optional<WorkflowApproval> findByInstanceIdAndStepId(@Param("instanceId") UUID instanceId, 
                                                         @Param("stepId") UUID stepId);
    
    @Query("SELECT wa FROM WorkflowApproval wa WHERE wa.approver.id = :approverId " +
           "ORDER BY wa.approvedAt DESC")
    Page<WorkflowApproval> findByApproverId(@Param("approverId") UUID approverId, Pageable pageable);
}
