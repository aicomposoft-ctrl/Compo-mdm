package com.compo.mdm.repository;

import com.compo.mdm.entity.Workflow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {
    
    Optional<Workflow> findByModelIdAndName(UUID modelId, String name);
    
    List<Workflow> findByModelId(UUID modelId);
    
    @Query("SELECT w FROM Workflow w WHERE w.model.id = :modelId AND w.status = 'ACTIVE'")
    Optional<Workflow> findActiveByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT COUNT(w) FROM Workflow w WHERE w.model.id = :modelId")
    long countByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT w FROM Workflow w WHERE w.status = :status")
    List<Workflow> findByStatus(@Param("status") Workflow.Status status);
}
