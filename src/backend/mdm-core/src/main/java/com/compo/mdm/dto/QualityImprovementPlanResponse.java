package com.compo.mdm.dto;

import com.compo.mdm.entity.QualityImprovementPlan;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityImprovementPlanResponse {
    private UUID id;
    private UUID modelId;
    private String modelName;
    private String name;
    private String description;
    private QualityImprovementPlan.Status status;
    private UUID createdById;
    private String createdByUsername;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<QualityImprovementTaskResponse> tasks;
}
