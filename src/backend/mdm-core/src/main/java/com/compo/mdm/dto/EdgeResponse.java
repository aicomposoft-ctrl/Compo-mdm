package com.compo.mdm.dto;

import com.compo.mdm.entity.Relationship;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EdgeResponse {
    private UUID id;
    private UUID sourceId;
    private UUID targetId;
    private UUID relationshipTypeId;
    private String relationshipTypeName;
    private Relationship.Direction direction;
    private Map<String, Object> metadata;
}
