package com.compo.mdm.repository;

import com.compo.mdm.entity.RecordHierarchy;
import com.compo.mdm.entity.Record;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RecordHierarchyRepository extends JpaRepository<RecordHierarchy, UUID> {
    List<RecordHierarchy> findByRecordId(UUID recordId);
    // Поиск всех иерархий, где указанный объект является родителем
    List<RecordHierarchy> findByParentRecord(Record parentRecord);
    List<RecordHierarchy> findByHierarchyType(String hierarchyType);
    Optional<RecordHierarchy> findByRecordIdAndHierarchyType(UUID recordId, String hierarchyType);
    List<RecordHierarchy> findByPathStartingWith(String pathPrefix);
}
