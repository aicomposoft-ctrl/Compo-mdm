package com.compo.mdm.repository;

import com.compo.mdm.entity.ModelPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ModelPermissionRepository extends JpaRepository<ModelPermission, UUID> {
    List<ModelPermission> findByModelId(UUID modelId);
    List<ModelPermission> findByRoleId(UUID roleId);
    Optional<ModelPermission> findByModelIdAndRoleId(UUID modelId, UUID roleId);
}
