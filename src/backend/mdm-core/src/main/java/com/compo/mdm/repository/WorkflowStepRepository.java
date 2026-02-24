package com.compo.mdm.repository;

import com.compo.mdm.entity.WorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, UUID> {
    
    List<WorkflowStep> findByWorkflowIdOrderByStepOrder(UUID workflowId);
    
    Optional<WorkflowStep> findByWorkflowIdAndStepOrder(UUID workflowId, Integer stepOrder);
    
    @Query("SELECT COUNT(ws) FROM WorkflowStep ws WHERE ws.workflow.id = :workflowId")
    long countByWorkflowId(@Param("workflowId") UUID workflowId);
    
    void deleteByWorkflowId(UUID workflowId);
}
