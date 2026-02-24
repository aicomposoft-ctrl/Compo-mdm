package com.compo.mdm.repository;

import com.compo.mdm.entity.Attribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AttributeRepository extends JpaRepository<Attribute, UUID> {

    List<Attribute> findByModelId(UUID modelId);

    boolean existsByModelIdAndName(UUID modelId, String name);
}
