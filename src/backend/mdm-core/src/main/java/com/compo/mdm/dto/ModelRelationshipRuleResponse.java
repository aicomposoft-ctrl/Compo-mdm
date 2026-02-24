package com.compo.mdm.dto;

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
public class ModelRelationshipRuleResponse {
    private UUID id;
    private UUID sourceModelId;
    private String sourceModelName;
    private UUID targetModelId;
    private String targetModelName;
    private UUID relationshipTypeId;
    private String relationshipTypeName;
    private String cardinality; // ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY
    private Boolean allowed;
    private Integer maxConnections;
    private Map<String, Object> validationRules;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
