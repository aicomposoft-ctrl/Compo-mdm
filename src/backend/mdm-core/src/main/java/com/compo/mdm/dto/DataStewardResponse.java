package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataStewardResponse {
    private UUID id;
    private UUID userId;
    private String username;
    private UUID modelId;
    private String modelName;
    private UUID businessUnitId;
    private LocalDateTime assignedAt;
    private UUID assignedById;
    private String assignedByUsername;
}
