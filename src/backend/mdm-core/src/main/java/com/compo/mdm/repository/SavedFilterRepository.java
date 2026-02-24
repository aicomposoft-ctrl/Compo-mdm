package com.compo.mdm.repository;

import com.compo.mdm.entity.SavedFilter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SavedFilterRepository extends JpaRepository<SavedFilter, UUID> {
    
    List<SavedFilter> findByModelIdAndUserId(UUID modelId, UUID userId);
    
    List<SavedFilter> findByModelIdAndIsSharedTrue(UUID modelId);
    
    Optional<SavedFilter> findByIdAndUserId(UUID id, UUID userId);
    
    void deleteByIdAndUserId(UUID id, UUID userId);
}
