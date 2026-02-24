package com.compo.mdm.repository;

import com.compo.mdm.entity.DataSteward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DataStewardRepository extends JpaRepository<DataSteward, UUID> {
    
    @Query("SELECT s FROM DataSteward s WHERE s.model.id = :modelId")
    List<DataSteward> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT s FROM DataSteward s WHERE s.user.id = :userId")
    List<DataSteward> findByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT s FROM DataSteward s WHERE s.user.id = :userId AND s.model.id = :modelId")
    Optional<DataSteward> findByUserIdAndModelId(@Param("userId") UUID userId, @Param("modelId") UUID modelId);
}
