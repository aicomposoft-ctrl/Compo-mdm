package com.compo.mdm.repository;

import com.compo.mdm.entity.ModelRelationshipRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ModelRelationshipRuleRepository extends JpaRepository<ModelRelationshipRule, UUID> {
    
    @Query("SELECT r FROM ModelRelationshipRule r WHERE r.sourceModel.id = :sourceModelId " +
           "AND r.targetModel.id = :targetModelId " +
           "AND r.relationshipType.id = :typeId")
    Optional<ModelRelationshipRule> findBySourceAndTargetAndType(
        @Param("sourceModelId") UUID sourceModelId,
        @Param("targetModelId") UUID targetModelId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT r FROM ModelRelationshipRule r WHERE r.sourceModel.id = :modelId")
    List<ModelRelationshipRule> findBySourceModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT r FROM ModelRelationshipRule r WHERE r.targetModel.id = :modelId")
    List<ModelRelationshipRule> findByTargetModelId(@Param("modelId") UUID modelId);
}
