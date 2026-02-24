package com.compo.mdm.dto;

import com.compo.mdm.entity.Relationship;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
public class BatchCreateRelationshipRequest {
    
    @NotEmpty(message = "Source record IDs are required")
    private List<UUID> sourceRecordIds;
    
    @NotNull(message = "Target record ID is required")
    private UUID targetRecordId;
    
    @NotNull(message = "Relationship type ID is required")
    private UUID relationshipTypeId;
    
    @NotNull(message = "Direction is required")
    private Relationship.Direction direction;
    
    private Map<String, Object> metadata;
}
