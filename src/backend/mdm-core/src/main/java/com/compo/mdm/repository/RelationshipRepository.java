package com.compo.mdm.repository;

import com.compo.mdm.entity.Relationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RelationshipRepository extends JpaRepository<Relationship, UUID> {
    
    @Query("SELECT r FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId AND r.deletedAt IS NULL")
    List<Relationship> findBySourceRecordId(@Param("sourceRecordId") UUID sourceRecordId);
    
    @Query("SELECT r FROM Relationship r WHERE r.targetRecord.id = :targetRecordId AND r.deletedAt IS NULL")
    List<Relationship> findByTargetRecordId(@Param("targetRecordId") UUID targetRecordId);
    
    @Query("SELECT r FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId " +
           "AND r.relationshipType.id = :typeId AND r.deletedAt IS NULL")
    List<Relationship> findBySourceAndType(
        @Param("sourceRecordId") UUID sourceRecordId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT r FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId " +
           "AND r.targetRecord.id = :targetRecordId " +
           "AND r.relationshipType.id = :typeId " +
           "AND r.deletedAt IS NULL")
    Optional<Relationship> findBySourceAndTargetAndType(
        @Param("sourceRecordId") UUID sourceRecordId,
        @Param("targetRecordId") UUID targetRecordId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT COUNT(r) FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId " +
           "AND r.relationshipType.id = :typeId AND r.deletedAt IS NULL")
    long countBySourceAndType(
        @Param("sourceRecordId") UUID sourceRecordId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT r FROM Relationship r WHERE " +
           "(r.sourceRecord.id = :recordId OR r.targetRecord.id = :recordId) " +
           "AND r.deletedAt IS NULL")
    List<Relationship> findByRecordId(@Param("recordId") UUID recordId);
}
