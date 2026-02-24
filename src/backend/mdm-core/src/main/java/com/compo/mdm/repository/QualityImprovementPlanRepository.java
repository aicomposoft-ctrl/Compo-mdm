package com.compo.mdm.repository;

import com.compo.mdm.entity.QualityImprovementPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QualityImprovementPlanRepository extends JpaRepository<QualityImprovementPlan, UUID> {
    
    @Query("SELECT p FROM QualityImprovementPlan p WHERE p.model.id = :modelId")
    List<QualityImprovementPlan> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT p FROM QualityImprovementPlan p WHERE p.model.id = :modelId AND p.name = :name")
    Optional<QualityImprovementPlan> findByModelIdAndName(@Param("modelId") UUID modelId, @Param("name") String name);
    
    @Query("SELECT p FROM QualityImprovementPlan p WHERE p.status = :status")
    List<QualityImprovementPlan> findByStatus(@Param("status") QualityImprovementPlan.Status status);
}
