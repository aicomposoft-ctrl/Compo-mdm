package com.compo.mdm.repository;

import com.compo.mdm.entity.DataQualityScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DataQualityScoreRepository extends JpaRepository<DataQualityScore, UUID> {
    
    @Query("SELECT s FROM DataQualityScore s WHERE s.record.id = :recordId")
    Optional<DataQualityScore> findByRecordId(@Param("recordId") UUID recordId);
    
    @Query("SELECT s FROM DataQualityScore s WHERE s.model.id = :modelId")
    List<DataQualityScore> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT s FROM DataQualityScore s WHERE s.model.id = :modelId " +
           "AND s.calculatedAt BETWEEN :dateFrom AND :dateTo")
    List<DataQualityScore> findByModelIdAndCalculatedAtBetween(
        @Param("modelId") UUID modelId,
        @Param("dateFrom") LocalDateTime dateFrom,
        @Param("dateTo") LocalDateTime dateTo
    );
    
    @Query("SELECT COALESCE(AVG(s.overallScore), 0) FROM DataQualityScore s WHERE s.model.id = :modelId")
    BigDecimal getAverageScoreByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT COUNT(s) FROM DataQualityScore s WHERE s.model.id = :modelId " +
           "AND s.overallScore < :threshold")
    long countLowQualityRecords(@Param("modelId") UUID modelId, @Param("threshold") BigDecimal threshold);
}
