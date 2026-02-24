package com.compo.mdm.dto;

import com.compo.mdm.entity.RelationshipType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipTypeResponse {
    private UUID id;
    private String name;
    private String description;
    private RelationshipType.DirectionType directionType;
    private RelationshipType.Cardinality cardinality;
    private Map<String, Object> validationRules;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
