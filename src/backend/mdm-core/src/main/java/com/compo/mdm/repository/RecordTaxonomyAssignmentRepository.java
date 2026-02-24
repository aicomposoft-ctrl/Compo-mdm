package com.compo.mdm.repository;

import com.compo.mdm.entity.RecordTaxonomyAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RecordTaxonomyAssignmentRepository extends JpaRepository<RecordTaxonomyAssignment, UUID> {
    List<RecordTaxonomyAssignment> findByRecordId(UUID recordId);
    List<RecordTaxonomyAssignment> findByCategoryId(UUID categoryId);
    Optional<RecordTaxonomyAssignment> findByRecordIdAndCategoryId(UUID recordId, UUID categoryId);
    boolean existsByRecordIdAndCategoryId(UUID recordId, UUID categoryId);
    void deleteByRecordId(UUID recordId);
    void deleteByCategoryId(UUID categoryId);
}
