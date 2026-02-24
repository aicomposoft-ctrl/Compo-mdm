package com.compo.mdm.repository;

import com.compo.mdm.entity.RoleDelegation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface RoleDelegationRepository extends JpaRepository<RoleDelegation, UUID> {
    @Query("SELECT rd FROM RoleDelegation rd WHERE rd.delegatee.id = :userId " +
           "AND rd.startDate <= :now AND rd.endDate >= :now AND rd.revokedAt IS NULL")
    List<RoleDelegation> findActiveDelegationsForUser(
        @Param("userId") UUID userId,
        @Param("now") LocalDateTime now
    );
    
    @Query("SELECT rd FROM RoleDelegation rd WHERE rd.delegator.id = :userId")
    List<RoleDelegation> findByDelegatorId(@Param("userId") UUID userId);
    
    @Query("SELECT rd FROM RoleDelegation rd WHERE rd.delegatee.id = :userId")
    List<RoleDelegation> findByDelegateeId(@Param("userId") UUID userId);
}
