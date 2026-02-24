package com.compo.mdm.dto;

import com.compo.mdm.entity.Relationship;
import jakarta.validation.constraints.NotNull;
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
public class CreateRelationshipRequest {
    
    @NotNull(message = "Source record ID is required")
    private UUID sourceRecordId;
    
    @NotNull(message = "Target record ID is required")
    private UUID targetRecordId;
    
    @NotNull(message = "Relationship type ID is required")
    private UUID relationshipTypeId;
    
    @NotNull(message = "Direction is required")
    private Relationship.Direction direction;
    
    private Map<String, Object> metadata;
}
