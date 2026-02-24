package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CalculateScoresRequest {
    
    private UUID recordId; // Опционально, если для всех записей модели
    
    @NotNull(message = "Model ID is required")
    private UUID modelId;
}
