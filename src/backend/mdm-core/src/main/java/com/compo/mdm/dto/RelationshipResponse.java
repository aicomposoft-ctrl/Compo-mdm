package com.compo.mdm.dto;

import com.compo.mdm.entity.Relationship;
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
public class RelationshipResponse {
    private UUID id;
    private UUID sourceRecordId;
    private String sourceRecordName;
    private UUID sourceModelId;
    private UUID targetRecordId;
    private String targetRecordName;
    private UUID targetModelId;
    private RelationshipTypeResponse relationshipType;
    private Relationship.Direction direction;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
    private UUID createdBy;
    private String createdByUsername;
}
