package com.compo.mdm.repository;

import com.compo.mdm.entity.DataQualityMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DataQualityMetricRepository extends JpaRepository<DataQualityMetric, UUID> {
    
    @Query("SELECT m FROM DataQualityMetric m WHERE m.model.id = :modelId AND m.isActive = true")
    List<DataQualityMetric> findByModelIdAndIsActiveTrue(@Param("modelId") UUID modelId);
    
    @Query("SELECT m FROM DataQualityMetric m WHERE m.model.id = :modelId")
    List<DataQualityMetric> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT m FROM DataQualityMetric m WHERE m.model.id = :modelId AND m.name = :name")
    Optional<DataQualityMetric> findByModelIdAndName(@Param("modelId") UUID modelId, @Param("name") String name);
    
    @Query("SELECT COALESCE(SUM(m.weight), 0) FROM DataQualityMetric m WHERE m.model.id = :modelId AND m.isActive = true")
    BigDecimal getTotalWeightByModelId(@Param("modelId") UUID modelId);
}
