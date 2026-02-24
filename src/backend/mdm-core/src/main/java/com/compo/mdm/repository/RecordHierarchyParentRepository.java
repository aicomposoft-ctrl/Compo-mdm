package com.compo.mdm.repository;

import com.compo.mdm.entity.RecordHierarchyParent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RecordHierarchyParentRepository extends JpaRepository<RecordHierarchyParent, UUID> {
    List<RecordHierarchyParent> findByRecordId(UUID recordId);
    List<RecordHierarchyParent> findByParentRecordId(UUID parentRecordId);
    List<RecordHierarchyParent> findByRecordIdAndHierarchyType(UUID recordId, String hierarchyType);
    List<RecordHierarchyParent> findByParentRecordIdAndHierarchyType(UUID parentRecordId, String hierarchyType);
    void deleteByRecordIdAndHierarchyType(UUID recordId, String hierarchyType);
}
