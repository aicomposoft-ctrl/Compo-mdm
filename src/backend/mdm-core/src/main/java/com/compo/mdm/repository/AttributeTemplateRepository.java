package com.compo.mdm.repository;

import com.compo.mdm.entity.AttributeTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttributeTemplateRepository extends JpaRepository<AttributeTemplate, UUID> {
    List<AttributeTemplate> findByCreatedBy(UUID createdBy);
    
    @Query("SELECT t FROM AttributeTemplate t WHERE " +
           "LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    List<AttributeTemplate> searchByNameOrDescription(@Param("search") String search);
    
    @Query("SELECT t FROM AttributeTemplate t ORDER BY t.usageCount DESC")
    List<AttributeTemplate> findAllOrderByUsageCountDesc();
    
    Optional<AttributeTemplate> findByNameAndCreatedBy(String name, UUID createdBy);
}
