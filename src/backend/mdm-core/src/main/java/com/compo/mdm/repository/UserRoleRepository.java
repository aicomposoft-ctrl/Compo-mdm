package com.compo.mdm.repository;

import com.compo.mdm.entity.UserRoleAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRoleAssignment, UUID> {
    List<UserRoleAssignment> findByUserId(UUID userId);
    List<UserRoleAssignment> findByRoleId(UUID roleId);
    boolean existsByUserIdAndRoleId(UUID userId, UUID roleId);
    void deleteByUserIdAndRoleId(UUID userId, UUID roleId);
    
    @Query("SELECT ur FROM UserRoleAssignment ur WHERE ur.user.id = :userId")
    List<UserRoleAssignment> findUserRolesWithDetails(@Param("userId") UUID userId);
    
    @Query("SELECT ur FROM UserRoleAssignment ur WHERE ur.role.id IN :roleIds")
    List<UserRoleAssignment> findByRoleIdIn(@Param("roleIds") List<UUID> roleIds);
}
