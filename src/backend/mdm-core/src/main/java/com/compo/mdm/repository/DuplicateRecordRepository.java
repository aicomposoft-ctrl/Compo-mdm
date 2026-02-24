package com.compo.mdm.repository;

import com.compo.mdm.entity.DuplicateRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DuplicateRecordRepository extends JpaRepository<DuplicateRecord, UUID> {
    List<DuplicateRecord> findByDuplicateGroupId(UUID duplicateGroupId);
    List<DuplicateRecord> findByRecordId(UUID recordId);
    DuplicateRecord findByDuplicateGroupIdAndIsGoldenTrue(UUID duplicateGroupId);
}
