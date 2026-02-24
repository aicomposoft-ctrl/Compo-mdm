package com.compo.mdm.dto;

import com.compo.mdm.entity.RelationshipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class CreateRelationshipTypeRequest {
    
    @NotBlank(message = "Name is required")
    @Size(min = 1, max = 255, message = "Name must be between 1 and 255 characters")
    private String name;
    
    private String description;
    
    @NotNull(message = "Direction type is required")
    private RelationshipType.DirectionType directionType;
    
    @NotNull(message = "Cardinality is required")
    private RelationshipType.Cardinality cardinality;
    
    private Map<String, Object> validationRules;
}
