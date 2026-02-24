package com.compo.mdm.repository;

import com.compo.mdm.entity.QualityImprovementTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface QualityImprovementTaskRepository extends JpaRepository<QualityImprovementTask, UUID> {
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.plan.id = :planId")
    List<QualityImprovementTask> findByPlanId(@Param("planId") UUID planId);
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.assignedTo.id = :userId")
    List<QualityImprovementTask> findByAssignedTo(@Param("userId") UUID userId);
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.status = :status")
    List<QualityImprovementTask> findByStatus(@Param("status") QualityImprovementTask.Status status);
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.dueDate < :date " +
           "AND t.status NOT IN ('COMPLETED', 'CANCELLED')")
    List<QualityImprovementTask> findOverdueTasks(@Param("date") LocalDate date);
}
