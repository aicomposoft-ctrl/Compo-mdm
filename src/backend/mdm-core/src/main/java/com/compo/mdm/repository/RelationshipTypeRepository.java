package com.compo.mdm.repository;

import com.compo.mdm.entity.RelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RelationshipTypeRepository extends JpaRepository<RelationshipType, UUID> {
    
    Optional<RelationshipType> findByName(String name);
    
    List<RelationshipType> findByIsActiveTrue();
    
    @Query("SELECT rt FROM RelationshipType rt WHERE rt.isActive = true")
    List<RelationshipType> findAllActive();
}
