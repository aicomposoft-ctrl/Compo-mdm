package com.compo.mdm.repository;

import com.compo.mdm.entity.ChangeRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, UUID> {
    
    List<ChangeRequest> findByRecordId(UUID recordId);
    
    @Query("SELECT cr FROM ChangeRequest cr WHERE cr.record.id = :recordId ORDER BY cr.createdAt DESC")
    List<ChangeRequest> findByRecordIdOrderByCreatedAtDesc(@Param("recordId") UUID recordId);
    
    @Query("SELECT cr FROM ChangeRequest cr WHERE cr.status = :status")
    List<ChangeRequest> findByStatus(@Param("status") ChangeRequest.Status status);
    
    @Query("SELECT cr FROM ChangeRequest cr WHERE cr.requestedBy.id = :userId ORDER BY cr.createdAt DESC")
    Page<ChangeRequest> findByRequestedBy(@Param("userId") UUID userId, Pageable pageable);
}
