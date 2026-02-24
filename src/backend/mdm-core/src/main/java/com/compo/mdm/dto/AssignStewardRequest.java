package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class AssignStewardRequest {
    
    @NotNull(message = "User ID is required")
    private UUID userId;
    
    @NotNull(message = "Model ID is required")
    private UUID modelId;
    
    private UUID businessUnitId; // Опционально
}
