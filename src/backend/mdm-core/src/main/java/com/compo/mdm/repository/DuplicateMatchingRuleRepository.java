package com.compo.mdm.repository;

import com.compo.mdm.entity.DuplicateMatchingRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DuplicateMatchingRuleRepository extends JpaRepository<DuplicateMatchingRule, UUID> {
    List<DuplicateMatchingRule> findByModelIdAndIsActiveTrue(UUID modelId);
    List<DuplicateMatchingRule> findByModelId(UUID modelId);
}
