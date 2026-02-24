package com.compo.mdm.repository;

import com.compo.mdm.entity.ModelLayout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ModelLayoutRepository extends JpaRepository<ModelLayout, UUID> {
    Optional<ModelLayout> findByModelId(UUID modelId);
    void deleteByModelId(UUID modelId);
}
