package com.compo.mdm.repository;

import com.compo.mdm.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    @Query("SELECT COUNT(u) FROM User u WHERE u.tenantId = :tenantId OR u.tenantId IS NULL")
    long countByTenantIdOrNull(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(u) FROM User u WHERE (u.tenantId = :tenantId OR u.tenantId IS NULL) AND u.enabled = true")
    long countActiveByTenantIdOrNull(@Param("tenantId") UUID tenantId);
}
