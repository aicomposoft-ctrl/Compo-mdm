package com.compo.mdm.repository;

import com.compo.mdm.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {
    Optional<Permission> findByName(String name);
    List<Permission> findByResourceType(Permission.ResourceType resourceType);
    Optional<Permission> findByResourceTypeAndAction(
        Permission.ResourceType resourceType,
        Permission.Action action
    );
}
